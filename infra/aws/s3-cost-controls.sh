#!/usr/bin/env bash
# Applies the cost-saving settings for the report evidence bucket and creates the budget alerts.
# Needs the AWS CLI v2, signed in as an administrator of the account (NOT the application's IAM user).
#
#   ALERT_EMAIL=you@example.com ./infra/aws/s3-cost-controls.sh
#
# Optional: BUCKET (default report-evidence-bucket), BUDGET_AMOUNT (default 1.00), BUDGET_UNIT (default USD).
# Safe to run again: every step checks the current state first.
set -euo pipefail

BUCKET="${BUCKET:-report-evidence-bucket}"
BUDGET_AMOUNT="${BUDGET_AMOUNT:-1.00}"
BUDGET_UNIT="${BUDGET_UNIT:-USD}"
: "${ALERT_EMAIL:?Set ALERT_EMAIL to the address that should receive budget alerts}"

ACCOUNT_ID="$(aws sts get-caller-identity --query Account --output text)"
echo "Account ${ACCOUNT_ID}, bucket ${BUCKET}"

echo "1. Blocking all public access (the app uses presigned links, nothing has to be public)"
aws s3api put-public-access-block --bucket "$BUCKET" --public-access-block-configuration \
  BlockPublicAcls=true,IgnorePublicAcls=true,BlockPublicPolicy=true,RestrictPublicBuckets=true

echo "2. Disabling ACLs (bucket owner owns every object)"
aws s3api put-bucket-ownership-controls --bucket "$BUCKET" \
  --ownership-controls 'Rules=[{ObjectOwnership=BucketOwnerEnforced}]'

echo "3. Default encryption SSE-S3 (free; SSE-KMS would add KMS request charges)"
aws s3api put-bucket-encryption --bucket "$BUCKET" --server-side-encryption-configuration \
  '{"Rules":[{"ApplyServerSideEncryptionByDefault":{"SSEAlgorithm":"AES256"},"BucketKeyEnabled":false}]}'

echo "4. Removing replication (doubles storage and adds transfer charges)"
if aws s3api get-bucket-replication --bucket "$BUCKET" >/dev/null 2>&1; then
  aws s3api delete-bucket-replication --bucket "$BUCKET"
  echo "   replication configuration deleted"
else
  echo "   no replication configured"
fi

echo "5. Suspending versioning (every overwrite/delete would otherwise keep a billed copy)"
VERSIONING="$(aws s3api get-bucket-versioning --bucket "$BUCKET" --query Status --output text)"
if [ "$VERSIONING" = "Enabled" ]; then
  aws s3api put-bucket-versioning --bucket "$BUCKET" --versioning-configuration Status=Suspended
  echo "   versioning suspended (it can never be fully turned off once enabled; the lifecycle rule below removes old versions)"
else
  echo "   versioning is ${VERSIONING/None/off}"
fi

echo "6. Disabling server access logging (log files are stored and billed too)"
LOGGING="$(aws s3api get-bucket-logging --bucket "$BUCKET" --query LoggingEnabled --output text 2>/dev/null || true)"
if [ -n "$LOGGING" ] && [ "$LOGGING" != "None" ]; then
  aws s3api put-bucket-logging --bucket "$BUCKET" --bucket-logging-status '{}'
  echo "   access logging disabled"
else
  echo "   access logging is off"
fi

echo "7. Lifecycle rules: abort unfinished uploads, delete old versions and leftover delete markers"
aws s3api put-bucket-lifecycle-configuration --bucket "$BUCKET" --lifecycle-configuration '{
  "Rules": [
    {
      "ID": "abort-incomplete-multipart-uploads",
      "Status": "Enabled",
      "Filter": { "Prefix": "" },
      "AbortIncompleteMultipartUpload": { "DaysAfterInitiation": 1 }
    },
    {
      "ID": "delete-noncurrent-versions",
      "Status": "Enabled",
      "Filter": { "Prefix": "" },
      "NoncurrentVersionExpiration": { "NoncurrentDays": 1 },
      "Expiration": { "ExpiredObjectDeleteMarker": true }
    }
  ]
}'

echo "8. Checking for other paid bucket features (report only, nothing is changed)"
warn_if_any() {
  local count; count="$("${@:2}" 2>/dev/null || echo 0)"
  if [ "$count" != "0" ] && [ "$count" != "None" ] && [ -n "$count" ]; then
    echo "   WARNING: $1 is configured; remove it in the S3 console unless you need it"
  fi
}
warn_if_any "S3 Inventory" aws s3api list-bucket-inventory-configurations --bucket "$BUCKET" --query 'length(InventoryConfigurationList || `[]`)' --output text
warn_if_any "Storage Class Analysis" aws s3api list-bucket-analytics-configurations --bucket "$BUCKET" --query 'length(AnalyticsConfigurationList || `[]`)' --output text
warn_if_any "CloudWatch request metrics" aws s3api list-bucket-metrics-configurations --bucket "$BUCKET" --query 'length(MetricsConfigurationList || `[]`)' --output text
warn_if_any "Intelligent-Tiering archive configuration" aws s3api list-bucket-intelligent-tiering-configurations --bucket "$BUCKET" --query 'length(IntelligentTieringConfigurationList || `[]`)' --output text
if [ "$(aws s3api get-bucket-accelerate-configuration --bucket "$BUCKET" --query Status --output text 2>/dev/null)" = "Enabled" ]; then
  echo "   WARNING: Transfer Acceleration is enabled; suspend it: aws s3api put-bucket-accelerate-configuration --bucket $BUCKET --accelerate-configuration Status=Suspended"
fi

notifications() {
  local out="[" sep=""
  for threshold in 50 80 100; do
    out+="${sep}{\"Notification\":{\"NotificationType\":\"ACTUAL\",\"ComparisonOperator\":\"GREATER_THAN\",\"Threshold\":${threshold},\"ThresholdType\":\"PERCENTAGE\"},\"Subscribers\":[{\"SubscriptionType\":\"EMAIL\",\"Address\":\"${ALERT_EMAIL}\"}]}"
    sep=","
  done
  out+=",{\"Notification\":{\"NotificationType\":\"FORECASTED\",\"ComparisonOperator\":\"GREATER_THAN\",\"Threshold\":100,\"ThresholdType\":\"PERCENTAGE\"},\"Subscribers\":[{\"SubscriptionType\":\"EMAIL\",\"Address\":\"${ALERT_EMAIL}\"}]}]"
  echo "$out"
}

create_budget() { # $1 = name, $2 = extra JSON fields (cost filter) or empty
  if aws budgets describe-budget --account-id "$ACCOUNT_ID" --budget-name "$1" >/dev/null 2>&1; then
    echo "   budget '$1' already exists"
    return
  fi
  aws budgets create-budget --account-id "$ACCOUNT_ID" \
    --budget "{\"BudgetName\":\"$1\",\"BudgetLimit\":{\"Amount\":\"${BUDGET_AMOUNT}\",\"Unit\":\"${BUDGET_UNIT}\"},\"TimeUnit\":\"MONTHLY\",\"BudgetType\":\"COST\"$2}" \
    --notifications-with-subscribers "$(notifications)"
  echo "   budget '$1' created: ${BUDGET_AMOUNT} ${BUDGET_UNIT}/month, alerts at 50/80/100% actual and 100% forecast"
}

echo "9. Budgets (email ALERTS, they do not stop any spending)"
create_budget "monthly-account-total" ""
create_budget "monthly-s3-only" ',"CostFilters":{"Service":["Amazon Simple Storage Service"]}'

echo
echo "Done. Next steps (see infra/aws/S3_COST_CONTROLS.md):"
echo " - attach infra/aws/app-user-policy.json to the application's IAM user and remove broader policies"
echo " - optional: add a budget action that attaches infra/aws/budget-deny-uploads-policy.json"
