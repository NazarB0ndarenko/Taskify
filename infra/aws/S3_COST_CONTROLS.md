# S3 cost controls

Goal: keep the S3 part of the AWS bill at about €1 per month or less. This is a student project, so the
settings favour low cost over scalability.

Prices below are approximate S3 Standard list prices for `us-east-1` at the time of writing. Check
<https://aws.amazon.com/s3/pricing/> for the current numbers.

## 1. What can cost money

| Operation | Where it happens in the app | Approx. price | Limited by |
|---|---|---|---|
| Storage | evidence files attached to reports | $0.023 per GB-month | 100 MB total quota (≈ $0.0023/month) |
| PUT requests | one per **new** file on `POST /api/v1/report` | $0.005 per 1,000 | 1,000-object cap, dedup, validation before upload |
| GET requests + data transfer out | a moderator opens an attachment link | $0.0004 per 1,000 GETs; transfer out: first 100 GB/month free (account-wide), then ~$0.09/GB | links only for moderators, 15-minute lifetime, files ≤ 2 MB |
| DELETE | cleanup after a failed report | free | none needed |
| Presigned link creation | `GET /moderator-dashboard/{id}` | free (signed locally, no request to AWS) | |
| Versioning, replication, access logs, inventory, analytics, request metrics, KMS, Transfer Acceleration | not used by the app | extra storage/requests/fees | `s3-cost-controls.sh` turns them off or warns |

Possible sources of unexpected costs that were found before this change:

- No total storage limit, and a 5 MB per-file limit.
- File type checked by extension only, so any content could be uploaded as `.png`.
- If the second of three files failed, the first one stayed in the bucket with nothing pointing to it.
  The same happened if saving the report failed after the upload.
- Re-submitting the same screenshot uploaded it again.
- Evidence links were plain `https://<bucket>.s3.amazonaws.com/<key>` URLs. Those only work when the
  bucket is publicly readable, which lets anyone download (and bill you for) every file.
- A new S3 client was built for every upload, and the SDK default retries every failed request 3 times.
- Leaked AWS keys. With broad IAM permissions this is by far the biggest risk (someone can start EC2 instances
  on your account). No keys were found in the git history.

## 2. Application-level restrictions (real technical limits)

All of these are enforced in the backend (`EvidenceServiceWithS3`), **before** any request is sent to S3:

| Restriction | Setting (`application.properties`) | Default |
|---|---|---|
| Max size per file | `app.evidence.max-file-size` and `spring.servlet.multipart.max-file-size` | 2 MB |
| Max request size | `spring.servlet.multipart.max-request-size` | 7 MB (3 files + text) |
| Max files per report | `CreateReportDto` `@Size(max = 3)` | 3 |
| Total stored bytes | `app.evidence.max-total-size` | 100 MB |
| Total stored objects (caps PUT requests) | `app.evidence.max-objects` | 1,000 |
| Kill switch for all uploads | `app.evidence.uploads-enabled` / env `EVIDENCE_UPLOADS_ENABLED` | `true` |
| Link lifetime | `app.evidence.link-lifetime` | 15 minutes |

Behaviour:

- **File type**: only `.jpg`/`.jpeg`, `.png` and `.pdf`, and the first bytes of the file must match
  (JPEG `FF D8 FF`, PNG signature, `%PDF-`). The content type is set by the server, never taken from the client.
- **All or nothing**: every file in a request is validated first. If one file is invalid, nothing is uploaded.
- **Duplicates**: the SHA-256 of each file is stored. A file that is already in the bucket (or appears twice
  in one request) is not uploaded again; the new evidence row points to the existing object. Duplicates
  don't count towards the quota.
- **Cleanup**: if an upload fails, the objects already uploaded by the same request are deleted. If saving
  the report fails after the upload, its evidence rows and objects are deleted. An object is only deleted
  when no other evidence row still uses it (`EvidenceService.deleteEvidences`). The application has no
  feature for deleting reports, so this is the only deletion path.
- **Private bucket**: moderators receive presigned GET links valid for 15 minutes instead of public URLs.
  The links are generated locally, so viewing a report makes no S3 request. Reopening the report gives a
  fresh link.
- **Fewer requests**: one shared S3 client, 1 retry instead of 3, storage class `STANDARD`, no ACLs.
- Errors return `400` with a readable `message` (e.g. "Evidence storage is full. Submit the report without
  attachments…"). Too-large multipart requests return `413`. Reports without attachments always work.

Database: migration `V22__add_evidence_storage_metadata.sql` adds `s3_key`, `size_bytes` and
`content_hash` to `evidences`. Rows that already point to the bucket get their `s3_key` filled from the URL.
Their size is unknown (`0`), so they don't count towards the 100 MB quota. Seed rows (`example.com` links)
are returned unchanged.

## 3. AWS settings you must configure

The AWS CLI on the development machine had no valid credentials, so **nothing has been changed in your AWS
account yet**. Run the script yourself, signed in as an **administrator** (not as the app's IAM user):

```bash
ALERT_EMAIL=you@example.com ./infra/aws/s3-cost-controls.sh
# optional: BUCKET=..., BUDGET_AMOUNT=1.00, BUDGET_UNIT=USD
```

It is safe to run more than once. It:

1. Blocks all public access on the bucket (all four settings).
2. Sets Object Ownership to "bucket owner enforced" (ACLs disabled).
3. Sets default encryption to SSE-S3 (free). SSE-KMS would add KMS request charges.
4. Deletes any replication configuration.
5. Suspends versioning if it is enabled. Versioning can't be fully switched off once enabled.
6. Disables server access logging.
7. Adds lifecycle rules: abort incomplete multipart uploads after 1 day, delete noncurrent versions after
   1 day, remove expired delete markers. Lifecycle expiration is free. There are deliberately no storage
   class transitions, because transitions are billed per object and the cheaper classes have minimum
   storage durations.
8. Warns if S3 Inventory, Storage Class Analysis, request metrics, Intelligent-Tiering archive
   configurations or Transfer Acceleration are enabled.
9. Creates two cost budgets of 1.00 USD/month: one for the whole account and one filtered to S3. Each
   alerts by email at 50%, 80% and 100% of actual spend and at 100% of forecast spend.

Steps the script does not do, which you must do in the console:

- **Restrict the app's IAM user** to `infra/aws/app-user-policy.json` (`PutObject`, `GetObject` and
  `DeleteObject` on `report-evidence-bucket/*` only) and remove any broader policy such as
  `AmazonS3FullAccess` or `AdministratorAccess`. `GetObject` is needed for presigned links. This is the
  most important protection: a leaked key then can't do anything except upload into this one bucket.
- **Rotate the keys** if they were ever shared, pasted somewhere or committed.
- **Budget currency**: AWS Budgets amounts are normally in USD. 1.00 USD is roughly €0.9–1.0. Use a
  lower amount (for example `BUDGET_AMOUNT=0.90`) if you want a margin.
- *(Optional)* **Budget action**: in Billing → Budgets → `monthly-s3-only` → *Add action*, choose
  "Apply IAM policy", select a policy created from `infra/aws/budget-deny-uploads-policy.json`, target the
  app's IAM user, threshold 100% actual, "run automatically". AWS needs an IAM role that allows
  `budgets.amazonaws.com` to attach policies; the console can create it for you.
  The first two action-enabled budgets are free.

## 4. Real limits vs. notifications

| Protection | Type |
|---|---|
| 2 MB per file, 3 files, 100 MB total, 1,000 objects, type/content checks, dedup, kill switch | **Real limit** (backend refuses the request; no S3 request is made) |
| Private bucket + Block Public Access + presigned 15-min links | **Real limit** (nobody can download without a valid link) |
| Least-privilege IAM policy for the app user | **Real limit** (once you attach it) |
| Lifecycle rules, versioning suspended, no replication/logging | **Real limit** on storage growth from those features |
| AWS Budgets at 50/80/100% | **Notification only**. Spending is not stopped. |
| Budget action that attaches the deny policy | **Automatic restriction, but delayed**. It runs only after billing data shows the overrun (billing data is updated a few times a day, so hours can pass), and it blocks only uploads. |

AWS has **no hard spending cap**, neither for S3 nor for the whole account. Budgets only send alerts.
Budget actions react only after billing data shows the overrun.

## 5. Costs that can still exceed €1

- **Other AWS services**. The S3 limits don't cover EC2, RDS, NAT gateways, Elastic IPs, etc. The
  account-wide budget only alerts. Check you have nothing else running.
- **Leaked credentials** with broad permissions. Attach the restricted IAM policy.
- **Downloads through a leaked presigned link**. Within its 15 minutes the link can be downloaded repeatedly.
  At ≤ 2 MB per file, 100 GB of free monthly transfer is about 50,000 downloads, so this is unlikely to cost
  anything, but it is not impossible.
- **Changing the limits** (`app.evidence.*`), running a second copy of the backend with its own database,
  or uploading to the bucket directly (console/CLI) bypasses the app's quota.
- **Free tier**: depending on when the account was created and which AWS free plan it is on, S3 may be
  covered by credits or by the legacy 12-month free tier, or not at all. The limits above keep the cost
  around a cent per month even without free tier.
- **Billing delay**: charges appear in billing up to ~24 hours late, so alerts arrive after the cost
  has already happened.
- **Tax**: VAT may be added on top of the usage cost.
- Requests that S3 rejects with AccessDenied because they come from outside your account are not billed.
  Requests your own credentials make always are.

## 6. Monitoring S3 spending (free options)

- **Billing → Bills**: the current month by service; open "Amazon Simple Storage Service".
- **Cost Explorer** (console is free; the API costs $0.01 per call): filter Service = S3, group by
  *Usage type* to see storage (`TimedStorage-ByteHrs`), PUTs (`Requests-Tier1`), GETs (`Requests-Tier2`)
  and transfer (`DataTransfer-Out-Bytes`).
- **Budgets** created by the script: Billing → Budgets shows actual and forecast spend.
- **S3 bucket → Metrics tab**: the free daily storage metrics (`BucketSizeBytes`, `NumberOfObjects`).
  Don't enable *request metrics*, which are billed CloudWatch metrics.
- **S3 Storage Lens default dashboard**: free metrics, updated daily.
- **The app itself**: the same numbers the quota uses (shared objects counted once):
  `SELECT COUNT(*), COALESCE(SUM(size_bytes), 0) FROM (SELECT DISTINCT s3_key, size_bytes FROM evidences WHERE s3_key IS NOT NULL) t;`
  The backend logs a warning when the quota is reached.

If an alert arrives: set `EVIDENCE_UPLOADS_ENABLED=false` and restart the backend (reports keep working
without attachments). Then look at Cost Explorer by usage type to find the cause.
