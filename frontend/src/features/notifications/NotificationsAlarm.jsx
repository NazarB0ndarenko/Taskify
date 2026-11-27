import { IoIosNotifications } from "react-icons/io";
import { MdNotificationsActive } from "react-icons/md";
import styled from "styled-components";
import { userHasUnreadNotifications } from "../services/apiNotifications";
import { useEffect, useState } from "react";
import { Modal } from "../../ui/Modal";
import { PulsateElement } from "../../ui/PulsateElement";
import Notifications from "./Notifications";

const IconWrapper = styled.button`
  font-size: 3rem;
  display: flex;
  align-items: center;
  flex-shrink: 0;
  color: var(--color-brand-700);
  background: none;
  border: none;
  border-radius: 50%;
  cursor: pointer;
`;

function NotificationsAlarm() {
  const [hasUnread, setHasUnread] = useState(false);

  const checkNotifications = async () => {
    const result = await userHasUnreadNotifications();
    setHasUnread(result);
  };

  useEffect(() => {
    checkNotifications();
    const interval = setInterval(checkNotifications, 10000); // 10s

    return () => clearInterval(interval);
  }, []);

  return (
    <Modal
      triggerElement={
        <IconWrapper
          type="button"
          aria-label={hasUnread ? "Notifications (unread)" : "Notifications"}
        >
          {hasUnread ? (
            <PulsateElement>
              <MdNotificationsActive />
            </PulsateElement>
          ) : (
            <IoIosNotifications />
          )}
        </IconWrapper>
      }
    >
      <Notifications checkHasUnread={checkNotifications} />
    </Modal>
  );
}

export default NotificationsAlarm;
