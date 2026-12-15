
import { useCallback, useEffect, useRef, useState } from "react";
import { useNavigate } from "react-router-dom";
import api from "../services/api";


import ResidentWorkspace from "../components/ResidentWorkspace";
import BarangayWorkspace from "../components/BarangayWorkspace";
import MaintenanceWorkspace from "../components/MaintenanceWorkspace";
import AdminWorkspace from "../components/AdminWorkspace";
import NotificationBell from "../components/NotificationBell";

const roleLabels = {
  RESIDENT: "Resident",
  BARANGAY_PERSONNEL: "Barangay Personnel",
  MAINTENANCE_PERSONNEL: "Maintenance Personnel",
  ADMIN: "Administrator",
};

const roleDescriptions = {
  RESIDENT: "Report community concerns and follow their progress.",
  BARANGAY_PERSONNEL: "Review community reports and coordinate their resolution.",
  MAINTENANCE_PERSONNEL: "Manage your assigned work and update repair progress.",
  ADMIN: "Manage user accounts and oversee system access.",
};

const roleWorkspaceLabels = {
  RESIDENT: "My Reports",
  BARANGAY_PERSONNEL: "Report Queue",
  MAINTENANCE_PERSONNEL: "Assigned Work",
  ADMIN: "User Management",
};

function Dashboard() {
  const navigate = useNavigate();
  const accountMenuRef = useRef(null);

  const [user, setUser] = useState(null);
  const [error, setError] = useState("");
  const [loading, setLoading] = useState(true);

  const [accountMenuOpen, setAccountMenuOpen] = useState(false);
  const [accountPanel, setAccountPanel] = useState("");

  const [summaryCards, setSummaryCards] = useState([]);
  const [summaryLoading, setSummaryLoading] = useState(true);
  const [notificationCount, setNotificationCount] = useState(0);

  const [editing, setEditing] = useState(false);
  const [fullName, setFullName] = useState("");
  const [saving, setSaving] = useState(false);
  const [success, setSuccess] = useState("");

  const [changingPassword, setChangingPassword] = useState(false);
  const [currentPassword, setCurrentPassword] = useState("");
  const [newPassword, setNewPassword] = useState("");
  const [confirmPassword, setConfirmPassword] = useState("");
  const [passwordSaving, setPasswordSaving] = useState(false);
  const [passwordError, setPasswordError] = useState("");
  const [passwordSuccess, setPasswordSuccess] = useState("");

  const [preferences, setPreferences] = useState(() => {
    try {
      const saved = localStorage.getItem("uiPreferences");
      return saved
        ? JSON.parse(saved)
        : { textSize: "standard", highContrast: false };
    } catch {
      return { textSize: "standard", highContrast: false };
    }
  });

  useEffect(() => {
    const fetchProfile = async () => {
      try {
        const response = await api.get("/auth/me");
        setUser(response.data);
        setFullName(response.data.fullName);
      } catch {
        localStorage.removeItem("token");
        setError("Your session has expired. Please log in again.");
      } finally {
        setLoading(false);
      }
    };

    fetchProfile();
  }, []);

  // Load overview statistics according to the user's role.
  useEffect(() => {
    if (!user) return;

    let active = true;

    const loadOverview = async () => {
      setSummaryLoading(true);

      try {
        if (user.role === "RESIDENT") {
          const [reportsResponse, notificationsResponse] =
            await Promise.all([
              api.get("/reports/my"),
              api.get("/notifications"),
            ]);

          if (!active) return;

          const reports = reportsResponse.data;
          const counts = (status) =>
            reports.filter((report) => report.status === status).length;

          setNotificationCount(notificationsResponse.data.length);

          setSummaryCards([
            { label: "My Reports", value: reports.length, accent: "blue" },
            {
              label: "Awaiting Review",
              value: counts("SUBMITTED") + counts("UNDER_REVIEW"),
              accent: "orange",
            },
            { label: "In Progress", value: counts("IN_PROGRESS"), accent: "teal" },
            { label: "Resolved", value: counts("RESOLVED"), accent: "green" },
          ]);
        }

        if (user.role === "BARANGAY_PERSONNEL") {
          const response = await api.get("/reports");

          if (!active) return;

          const reports = response.data;
          const counts = (status) =>
            reports.filter((report) => report.status === status).length;

          setSummaryCards([
            { label: "Total Reports", value: reports.length, accent: "blue" },
            { label: "New Reports", value: counts("SUBMITTED"), accent: "orange" },
            { label: "In Progress", value: counts("IN_PROGRESS"), accent: "teal" },
            { label: "Resolved", value: counts("RESOLVED"), accent: "green" },
          ]);
        }

        if (user.role === "MAINTENANCE_PERSONNEL") {
          const response = await api.get("/reports/assigned");

          if (!active) return;

          const reports = response.data;
          const counts = (status) =>
            reports.filter((report) => report.status === status).length;

          setSummaryCards([
            { label: "Assigned Reports", value: reports.length, accent: "blue" },
            { label: "Awaiting Work", value: counts("ASSIGNED"), accent: "orange" },
            { label: "In Progress", value: counts("IN_PROGRESS"), accent: "teal" },
            { label: "Resolved", value: counts("RESOLVED"), accent: "green" },
          ]);
        }

        if (user.role === "ADMIN") {
          const response = await api.get("/admin/users");

          if (!active) return;

          const users = response.data;
          const counts = (role) =>
            users.filter((account) => account.role === role).length;

          setSummaryCards([
            { label: "Total Users", value: users.length, accent: "blue" },
            { label: "Residents", value: counts("RESIDENT"), accent: "orange" },
            {
              label: "Barangay Personnel",
              value: counts("BARANGAY_PERSONNEL"),
              accent: "teal",
            },
            {
              label: "Maintenance Personnel",
              value: counts("MAINTENANCE_PERSONNEL"),
              accent: "green",
            },
          ]);
        }
      } catch (err) {
        console.error("Unable to load dashboard summary:", err);
      } finally {
        if (active) setSummaryLoading(false);
      }
    };

    loadOverview();

    return () => {
      active = false;
    };
  }, [user]);

  // Apply locally stored accessibility preferences.
  useEffect(() => {
    document.documentElement.dataset.textSize = preferences.textSize;
    document.documentElement.dataset.highContrast =
      preferences.highContrast ? "true" : "false";

    localStorage.setItem("uiPreferences", JSON.stringify(preferences));
  }, [preferences]);

  // Close the account menu when clicking outside or pressing Escape.
  useEffect(() => {
    if (!accountMenuOpen) return;

    const handleOutsideClick = (event) => {
      if (
        accountMenuRef.current &&
        !accountMenuRef.current.contains(event.target)
      ) {
        setAccountMenuOpen(false);
      }
    };

    const handleEscape = (event) => {
      if (event.key === "Escape") setAccountMenuOpen(false);
    };

    document.addEventListener("mousedown", handleOutsideClick);
    document.addEventListener("keydown", handleEscape);

    return () => {
      document.removeEventListener("mousedown", handleOutsideClick);
      document.removeEventListener("keydown", handleEscape);
    };
  }, [accountMenuOpen]);

  const scrollToSection = (id) => {
    document.getElementById(id)?.scrollIntoView({
      behavior: "smooth",
      block: "start",
    });
  };

  const openAccountPanel = (panel) => {
    setAccountMenuOpen(false);
    setAccountPanel(panel);
    setError("");
    setSuccess("");
    setPasswordError("");
    setPasswordSuccess("");

    if (panel === "profile") {
      setFullName(user.fullName);
      setEditing(false);
    }

    if (panel === "security") {
      setChangingPassword(false);
      setCurrentPassword("");
      setNewPassword("");
      setConfirmPassword("");
    }
  };

  const closeAccountPanel = () => {
    if (saving || passwordSaving) return;

    setAccountPanel("");
    setEditing(false);
    setChangingPassword(false);
    setError("");
    setPasswordError("");
  };

  const handleLogout = () => {
    localStorage.removeItem("token");
    navigate("/login");
  };

  const handleEdit = () => {
    setFullName(user.fullName);
    setSuccess("");
    setError("");
    setEditing(true);
  };

  const handleCancel = () => {
    setFullName(user.fullName);
    setEditing(false);
    setError("");
  };

  const handleSave = async (event) => {
    event.preventDefault();
    setError("");
    setSuccess("");

    if (!fullName.trim()) {
      setError("Full name is required.");
      return;
    }

    if (fullName.trim().length > 100) {
      setError("Full name must not exceed 100 characters.");
      return;
    }

    try {
      setSaving(true);

      const response = await api.put("/auth/me", {
        fullName: fullName.trim(),
      });

      setUser(response.data);
      setFullName(response.data.fullName);
      setEditing(false);
      setSuccess("Your profile was updated successfully.");
    } catch (err) {
      setError(
        err.response?.data?.message ||
          "Unable to update your profile. Please try again."
      );
    } finally {
      setSaving(false);
    }
  };

  const handleChangePassword = async (event) => {
    event.preventDefault();
    setPasswordError("");
    setPasswordSuccess("");

    if (newPassword.length < 8 || newPassword.length > 72) {
      setPasswordError("New password must be between 8 and 72 characters.");
      return;
    }

    if (newPassword !== confirmPassword) {
      setPasswordError("New passwords do not match.");
      return;
    }

    if (currentPassword === newPassword) {
      setPasswordError("New password must be different from current password.");
      return;
    }

    try {
      setPasswordSaving(true);

      const response = await api.put("/auth/change-password", {
        currentPassword,
        newPassword,
        confirmPassword,
      });

      setPasswordSuccess(
        typeof response.data === "string"
          ? response.data
          : response.data?.message || "Password changed successfully."
      );

      setCurrentPassword("");
      setNewPassword("");
      setConfirmPassword("");
      setChangingPassword(false);
    } catch (err) {
      setPasswordError(
        err.response?.data?.message ||
          "Unable to change password. Please check your current password."
      );
    } finally {
      setPasswordSaving(false);
    }
  };

  const workspaceLabel = roleWorkspaceLabels[user?.role] || "Workspace";
  const isResident = user?.role === "RESIDENT";

  const initial = user?.fullName?.trim()?.charAt(0)?.toUpperCase() || "U";

  if (loading) {
    return (
      <div className="dashboard-loading">
        <div className="loading-spinner" />
        <p>Preparing your dashboard...</p>
      </div>
    );
  }

  if (error && !user) {
    return (
      <div className="dashboard-container">
        <div className="workspace-card session-error-card">
          <h2>We couldn't open your dashboard</h2>
          <p className="error-message">{error}</p>
          <button className="login-blue-button" onClick={() => navigate("/login")}>
            Go to Login
          </button>
        </div>
      </div>
    );
  }

  if (!user) return null;

  return (
    <div className="dashboard-container redesigned-dashboard">
      <header className="app-topbar">
        <button
          className="brand-area"
          onClick={() => scrollToSection("dashboard-overview")}
          aria-label="Go to dashboard overview"
        >
          <span className="brand-symbol">C</span>
          <span className="brand-text">
            <strong>Community Issue Reporting</strong>
            <small>Community Services Portal</small>
          </span>
        </button>

        <nav className="main-navigation" aria-label="Main navigation">
          <button
            className="nav-link active"
            onClick={() => scrollToSection("dashboard-overview")}
          >
            Overview
          </button>

          <button
            className="nav-link"
            onClick={() => scrollToSection("role-workspace")}
          >
            {workspaceLabel}
          </button>

          
        </nav>
        <NotificationBell />

        <div className="account-menu-wrapper" ref={accountMenuRef}>
          <button
            className="account-menu-trigger"
            onClick={() => setAccountMenuOpen((open) => !open)}
            aria-expanded={accountMenuOpen}
            aria-haspopup="true"
          >
            <span className="account-avatar">{initial}</span>
            <span className="account-trigger-text">
              <strong>{user.fullName}</strong>
              <small>{roleLabels[user.role] || user.role}</small>
            </span>
            <span className="account-chevron" aria-hidden="true">▾</span>
          </button>

          {accountMenuOpen && (
            <div className="account-dropdown" role="menu">
              <div className="account-dropdown-heading">
                <strong>My Account</strong>
                <small>{user.email}</small>
              </div>

              <button
                role="menuitem"
                onClick={() => openAccountPanel("profile")}
              >
                <span className="menu-item-icon">◉</span>
                Profile Information
              </button>

              <button
                role="menuitem"
                onClick={() => openAccountPanel("security")}
              >
                <span className="menu-item-icon">◇</span>
                Password & Security
              </button>

              <button
                role="menuitem"
                onClick={() => openAccountPanel("preferences")}
              >
                <span className="menu-item-icon">☷</span>
                Display Preferences
              </button>

              <div className="dropdown-divider" />

              <button
                className="dropdown-logout"
                role="menuitem"
                onClick={handleLogout}
              >
                <span className="menu-item-icon">↪</span>
                Sign Out
              </button>
            </div>
          )}
        </div>
      </header>

      <main className="dashboard-content redesigned-dashboard-content">
        <section className="dashboard-welcome" id="dashboard-overview">
          <div className="welcome-copy">
            <span className="welcome-eyebrow">YOUR COMMUNITY PORTAL</span>
            <h1>Welcome back, {user.fullName}!</h1>
            <p>{roleDescriptions[user.role]}</p>

            <div className="welcome-role">
              <span className="role-indicator" />
              Signed in as {roleLabels[user.role]}
            </div>
          </div>

          <button
            className="welcome-action-button"
            onClick={() =>
              scrollToSection(isResident ? "report-submission" : "role-workspace")
            }
          >
            {isResident
              ? "+ Report a Community Issue"
              : `Open ${workspaceLabel}`}
          </button>
        </section>

        <section className="overview-section" aria-labelledby="overview-title">
          <div className="overview-section-heading">
            <div>
              <h2 id="overview-title">Your Overview</h2>
              <p>Here are the important updates for your account.</p>
            </div>
          </div>

          {summaryLoading ? (
            <div className="overview-loading">Loading your latest information...</div>
          ) : (
            <div className="overview-stat-grid">
              {summaryCards.map((card) => (
                <article
                  className={`overview-stat-card accent-${card.accent}`}
                  key={card.label}
                >
                  <span className="stat-label">{card.label}</span>
                  <strong className="stat-value">{card.value}</strong>
                  <span className="stat-caption">
                    {card.value === 1 ? "1 record" : `${card.value} records`}
                  </span>
                </article>
              ))}
            </div>
          )}
        </section>

        <section
          className="role-workspace-section"
          id="role-workspace"
          aria-label={workspaceLabel}
        >
          {isResident && <ResidentWorkspace />}

          {user.role === "BARANGAY_PERSONNEL" && <BarangayWorkspace />}

          {user.role === "MAINTENANCE_PERSONNEL" && (
            <MaintenanceWorkspace />
          )}

          {user.role === "ADMIN" && <AdminWorkspace currentUser={user} />}
        </section>
      </main>

      {accountPanel && (
        <div
          className="account-modal-backdrop"
          role="presentation"
          onMouseDown={(event) => {
            if (event.target === event.currentTarget) closeAccountPanel();
          }}
        >
          <section
            className="account-modal"
            role="dialog"
            aria-modal="true"
            aria-labelledby="account-modal-title"
          >
            <div className="account-modal-header">
              <div>
                <span className="modal-eyebrow">ACCOUNT SETTINGS</span>
                <h2 id="account-modal-title">
                  {accountPanel === "profile" && "Profile Information"}
                  {accountPanel === "security" && "Password & Security"}
                  {accountPanel === "preferences" && "Display Preferences"}
                </h2>
              </div>

              <button
                className="modal-close-button"
                onClick={closeAccountPanel}
                aria-label="Close account settings"
              >
                ×
              </button>
            </div>

            {accountPanel === "profile" && (
              <div className="account-modal-content">
                {success && <p className="success-message">{success}</p>}
                {error && <p className="error-message">{error}</p>}

                {!editing ? (
                  <>
                    <div className="profile-detail-row">
                      <span>Full Name</span>
                      <strong>{user.fullName}</strong>
                    </div>

                    <div className="profile-detail-row">
                      <span>Email Address</span>
                      <strong>{user.email}</strong>
                    </div>

                    <div className="profile-detail-row">
                      <span>Account Role</span>
                      <strong>{roleLabels[user.role]}</strong>
                    </div>

                    <button
                      className="primary-button account-modal-primary"
                      onClick={handleEdit}
                    >
                      Edit Profile
                    </button>
                  </>
                ) : (
                  <form onSubmit={handleSave}>
                    <div className="workspace-field">
                      <label htmlFor="fullName">Full Name</label>
                      <input
                        id="fullName"
                        type="text"
                        value={fullName}
                        onChange={(event) => setFullName(event.target.value)}
                        maxLength={100}
                        required
                      />
                    </div>

                    <div className="profile-detail-row">
                      <span>Email Address</span>
                      <strong>{user.email}</strong>
                    </div>

                    <div className="account-modal-actions">
                      <button
                        type="submit"
                        className="primary-button"
                        disabled={saving}
                      >
                        {saving ? "Saving..." : "Save Changes"}
                      </button>

                      <button
                        type="button"
                        className="secondary-button"
                        onClick={handleCancel}
                        disabled={saving}
                      >
                        Cancel
                      </button>
                    </div>
                  </form>
                )}
              </div>
            )}

            {accountPanel === "security" && (
              <div className="account-modal-content">
                {passwordError && (
                  <p className="error-message">{passwordError}</p>
                )}

                {passwordSuccess && (
                  <p className="success-message">{passwordSuccess}</p>
                )}

                {!changingPassword ? (
                  <>
                    <div className="security-information">
                      <span className="security-icon">✓</span>
                      <div>
                        <strong>Protect your account</strong>
                        <p>
                          Use a strong password that you do not use on other
                          websites.
                        </p>
                      </div>
                    </div>

                    <button
                      className="primary-button account-modal-primary"
                      onClick={() => setChangingPassword(true)}
                    >
                      Change Password
                    </button>
                  </>
                ) : (
                  <form onSubmit={handleChangePassword}>
                    <div className="workspace-field">
                      <label htmlFor="currentPassword">Current Password</label>
                      <input
                        id="currentPassword"
                        type="password"
                        value={currentPassword}
                        onChange={(event) =>
                          setCurrentPassword(event.target.value)
                        }
                        autoComplete="current-password"
                        required
                      />
                    </div>

                    <div className="workspace-field">
                      <label htmlFor="newPassword">New Password</label>
                      <input
                        id="newPassword"
                        type="password"
                        value={newPassword}
                        onChange={(event) => setNewPassword(event.target.value)}
                        minLength={8}
                        maxLength={72}
                        autoComplete="new-password"
                        required
                      />
                      <small>Use 8 to 72 characters.</small>
                    </div>

                    <div className="workspace-field">
                      <label htmlFor="confirmPassword">
                        Confirm New Password
                      </label>
                      <input
                        id="confirmPassword"
                        type="password"
                        value={confirmPassword}
                        onChange={(event) =>
                          setConfirmPassword(event.target.value)
                        }
                        minLength={8}
                        maxLength={72}
                        autoComplete="new-password"
                        required
                      />
                    </div>

                    <div className="account-modal-actions">
                      <button
                        type="submit"
                        className="primary-button"
                        disabled={passwordSaving}
                      >
                        {passwordSaving ? "Updating..." : "Update Password"}
                      </button>

                      <button
                        type="button"
                        className="secondary-button"
                        onClick={() => {
                          setChangingPassword(false);
                          setCurrentPassword("");
                          setNewPassword("");
                          setConfirmPassword("");
                          setPasswordError("");
                        }}
                        disabled={passwordSaving}
                      >
                        Cancel
                      </button>
                    </div>
                  </form>
                )}
              </div>
            )}

            {accountPanel === "preferences" && (
              <div className="account-modal-content">
                <p className="preferences-description">
                  Adjust how the website looks on this device. These choices
                  do not change your account or report information.
                </p>

                <div className="preference-control">
                  <div>
                    <strong>Text Size</strong>
                    <p>Choose a comfortable reading size.</p>
                  </div>

                  <select
                    value={preferences.textSize}
                    onChange={(event) =>
                      setPreferences((previous) => ({
                        ...previous,
                        textSize: event.target.value,
                      }))
                    }
                    aria-label="Text size"
                  >
                    <option value="standard">Standard</option>
                    <option value="large">Larger Text</option>
                  </select>
                </div>

                <div className="preference-control">
                  <div>
                    <strong>High Contrast</strong>
                    <p>Increase contrast between text and backgrounds.</p>
                  </div>

                  <label className="switch-control">
                    <input
                      type="checkbox"
                      checked={preferences.highContrast}
                      onChange={(event) =>
                        setPreferences((previous) => ({
                          ...previous,
                          highContrast: event.target.checked,
                        }))
                      }
                    />
                    <span className="switch-slider" />
                  </label>
                </div>

                <p className="preferences-saved">
                  Your display preferences are saved automatically on this
                  device.
                </p>
              </div>
            )}
          </section>
        </div>
      )}
    </div>
  );
}

export default Dashboard;
