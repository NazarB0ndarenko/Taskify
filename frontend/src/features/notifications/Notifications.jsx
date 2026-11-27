import { useAuthContext } from "../../context/AuthContext";
import { StyledTable } from "../../ui/StyledTable";
import { HeaderLine } from "../../ui/HeaderLine";
import useNotifications from "./useNotifications";
import { formatDate } from "../../helpers/functions";
import Button from "../../ui/Button";
import Heading from "../../ui/Heading";
import styled from "styled-components";
import { useEffect, useState } from "react";
import { MdDelete } from "react-icons/md";
import { FaMarker } from "react-icons/fa6";
import { IoMdCheckmarkCircle } from "react-icons/io";
import { useQueryClient } from "@tanstack/react-query";
import { deleteNotification, markAsRead } from "../services/apiNotifications";
import { SelectUnit } from "../../ui/SelectUnit";
import NoDataMessage from "../../ui/NoDataMessage";
import Select from "../../ui/Select";
import TableScroll from "../../ui/TableScroll";
import { PaginationControls } from "../../ui/Pagination";

const Container = styled.div`
  width: min(76rem, 82vw);
  display: flex;
  flex-direction: column;
  gap: 2rem;
`;

function Notifications({ checkHasUnread }) {
  const { logout } = useAuthContext();
  const [page, setPage] = useState(1);
  const [filterBy, setFilterBy] = useState("all");
  const { notifications, totalPages, isError } = useNotifications({
    logout,
    page,
    filterBy,
  });

  const queryClient = useQueryClient();

  useEffect(() => {
    if (page < 1 || isError) {
      setPage(1);
    } else if (page > totalPages) {
      setPage(totalPages);
    }
  }, [page, totalPages, isError]);

  return (
    <Container>
      <HeaderLine>
        <Heading spacing={2} as="h1">
          Notifications
        </Heading>
        <SelectUnit>
          <label htmlFor="filterBy">Filter by</label>
          <Select
            $compact
            onChange={(e) => {
              setFilterBy(e.target.value);
              setPage(1);
            }}
            value={filterBy}
            name="filterBy"
            id="filterBy"
          >
            <option value="all">All</option>
            <option value="read">Read</option>
            <option value="unread">Unread</option>
          </Select>
        </SelectUnit>
      </HeaderLine>
      {!notifications?.length ? (
        <NoDataMessage subject="notifications" />
      ) : (
        <TableScroll $minWidth="56rem">
          <StyledTable>
            <thead>
              <tr>
                <th>Title</th>
                <th>Message</th>
                <th>Received</th>
                <th>Mark as read</th>
                <th>Delete</th>
              </tr>
            </thead>
            <tbody>
              {notifications.map((notification, rowIndex) => {
                return (
                  <tr key={rowIndex}>
                    <td>{notification.title}</td>
                    <td>{notification.message}</td>
                    <td>{formatDate(notification.createdAt)}</td>
                    <td>
                      <p>
                        {!notification.hasBeenRead ? (
                          <Button
                            size="medium"
                            aria-label="Mark as read"
                            title="Mark as read"
                            onClick={async () => {
                              await markAsRead(notification.id, queryClient);
                              checkHasUnread();
                            }}
                          >
                            <FaMarker />
                          </Button>
                        ) : (
                          <IoMdCheckmarkCircle aria-label="Read" />
                        )}
                      </p>
                    </td>
                    <td>
                      <p>
                        <Button
                          variation="danger"
                          size="medium"
                          aria-label="Delete notification"
                          title="Delete notification"
                          onClick={async () => {
                            await deleteNotification(
                              notification.id,
                              queryClient,
                            );
                            checkHasUnread();
                          }}
                        >
                          <MdDelete />
                        </Button>
                      </p>
                    </td>
                  </tr>
                );
              })}
            </tbody>
            {totalPages > 1 && (
              <tfoot>
                <tr>
                  <td className="footer-pagination" colSpan={5}>
                    <PaginationControls
                      currentPage={page}
                      pagesTotal={totalPages}
                      onPrev={() => setPage((page) => page - 1)}
                      onNext={() => setPage((page) => page + 1)}
                    />
                  </td>
                </tr>
              </tfoot>
            )}
          </StyledTable>
        </TableScroll>
      )}
    </Container>
  );
}

export default Notifications;
