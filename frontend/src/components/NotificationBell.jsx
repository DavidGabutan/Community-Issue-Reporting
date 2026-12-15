import { useCallback, useEffect, useRef, useState } from "react";
import api from "../services/api";

function formatDate(date) {
  return date ? new Date(date).toLocaleString() : "Not available";
}

function NotificationBell() {
  const [isOpen, setIsOpen] = useState(false);
  const [notifications, setNotifications] = useState([]);
  const [unreadCount, setUnreadCount] = useState(0);

  const [loading, setLoading] = useState(false);
  const [markingId, setMarkingId] = useState(null);
  const [markingAll, setMarkingAll] = useState(false);

  const [error, setError] = useState("");

  const wrapperRef = useRef(null);

  const loadUnreadCount = useCallback(async () => {
    try {
      const response = await api.get("/notifications/unread-count");
      setUnreadCount(Number(response.data.unreadCount) || 0);
    } catch (err) {
      console.error("Unable to load unread notification count.", err);
    }
  }, []);

  const loadNotifications = useCallback(async () => {
    try {
      setLoading(true);
      setError("");

      const [notificationResponse, countResponse] = await Promise.all([
        api.get("/notifications"),
        api.get("/notifications/unread-count"),
      ]);

      setNotifications(notificationResponse.data);
      setUnreadCount(Number(countResponse.data.unreadCount) || 0);

    } catch (err) {
      setError(
        err.response?.data?.message ||
        "Unable to load notifications."
      );
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    loadUnreadCount();
  }, [loadUnreadCount]);

  useEffect(() => {
    if (isOpen) {
      loadNotifications();
    }
  }, [isOpen, loadNotifications]);

  useEffect(() => {
    if (!isOpen) return;

    const handleOutsideClick = (event) => {
      if (
        wrapperRef.current &&
        !wrapperRef.current.contains(event.target)
      ) {
        setIsOpen(false);
      }
    };

    const handleEscape = (event) => {
      if (event.key === "Escape") {
        setIsOpen(false);
      }
    };

    document.addEventListener("pointerdown", handleOutsideClick);
    document.addEventListener("keydown", handleEscape);

    return () => {
      document.removeEventListener("pointerdown", handleOutsideClick);
      document.removeEventListener("keydown", handleEscape);
    };
  }, [isOpen]);

  const handleMarkAsRead = async (notificationId) => {
    try {
      setMarkingId(notificationId);
      setError("");

      await api.patch(`/notifications/${notificationId}/read`);

      setNotifications((previous) =>
        previous.map((notification) =>
          notification.id === notificationId
            ? { ...notification, isRead: true }
            : notification
        )
      );

      setUnreadCount((previous) => Math.max(0, previous - 1));

    } catch (err) {
      setError(
        err.response?.data?.message ||
        "Unable to mark notification as read."
      );
    } finally {
      setMarkingId(null);
    }
  };

  const handleMarkAllAsRead = async () => {
    try {
      setMarkingAll(true);
      setError("");

      await api.patch("/notifications/read-all");

      setNotifications((previous) =>
        previous.map((notification) => ({
          ...notification,
          isRead: true,
        }))
      );

      setUnreadCount(0);

    } catch (err) {
      setError(
        err.response?.data?.message ||
        "Unable to mark all notifications as read."
      );
    } finally {
      setMarkingAll(false);
    }
  };

  return (
    <div className="notification-bell-wrapper" ref={wrapperRef}>
      <button
        type="button"
        className="notification-bell-trigger"
        onClick={() => setIsOpen((previous) => !previous)}
        aria-label={`Notifications, ${unreadCount} unread`}
        aria-expanded={isOpen}
        aria-haspopup="dialog"
        title="Notifications"
      >
        <svg
          viewBox="0 0 24 24"
          width="23"
          height="23"
          fill="none"
          stroke="currentColor"
          strokeWidth="1.8"
          strokeLinecap="round"
          strokeLinejoin="round"
          aria-hidden="true"
        >
          <path d="M18 8a6 6 0 0 0-12 0c0 7-3 7-3 9h18c0-2-3-2-3-9" />
          <path d="M10 21h4" />
        </svg>

        {unreadCount > 0 && (
          <span className="notification-unread-badge">
            {unreadCount > 99 ? "99+" : unreadCount}
          </span>
        )}
      </button>

      {isOpen && (
        <section
          className="notification-dropdown"
          role="dialog"
          aria-label="Notifications"
        >
          <div className="notification-dropdown-header">
            <div>
              <h3>Notifications</h3>
              <p>
                {unreadCount} unread notification
                {unreadCount !== 1 ? "s" : ""}
              </p>
            </div>

            <button
              type="button"
              className="notification-refresh-button"
              onClick={loadNotifications}
              disabled={loading}
            >
              {loading ? "Loading..." : "Refresh"}
            </button>
          </div>

          {error && (
            <p className="error-message notification-error">
              {error}
            </p>
          )}

          {unreadCount > 0 && (
            <div className="notification-dropdown-actions">
              <button
                type="button"
                onClick={handleMarkAllAsRead}
                disabled={markingAll}
              >
                {markingAll ? "Updating..." : "Mark all as read"}
              </button>
            </div>
          )}

          <div className="notification-list">
            {loading ? (
              <p className="empty-state">Loading notifications...</p>
            ) : notifications.length === 0 ? (
              <p className="empty-state">
                You have no notifications yet.
              </p>
            ) : (
              notifications.map((notification) => (
                <article
                  key={notification.id}
                  className={`notification-dropdown-item ${
                    notification.isRead ? "is-read" : "is-unread"
                  }`}
                >
                  <div className="notification-item-content">
                    <div className="notification-item-heading">
                      <strong>
                        {notification.reportTitle || "Report Update"}
                      </strong>

                      {!notification.isRead && (
                        <span className="notification-unread-dot" />
                      )}
                    </div>

                    {notification.referenceNumber && (
                      <small className="notification-reference">
                        {notification.referenceNumber}
                      </small>
                    )}

                    <p>{notification.message}</p>

                    <small>
                      {formatDate(notification.createdAt)}
                    </small>

                    {!notification.isRead && (
                      <button
                        type="button"
                        className="notification-mark-read"
                        onClick={() =>
                          handleMarkAsRead(notification.id)
                        }
                        disabled={markingId === notification.id}
                      >
                        {markingId === notification.id
                          ? "Updating..."
                          : "Mark as read"}
                      </button>
                    )}

                    {notification.isRead && (
                      <span className="notification-read-label">
                        Read
                      </span>
                    )}
                  </div>
                </article>
              ))
            )}
          </div>
        </section>
      )}
    </div>
  );
}

export default NotificationBell;