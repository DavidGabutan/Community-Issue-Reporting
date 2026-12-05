
import { useEffect, useState } from "react";
import { useNavigate } from "react-router-dom";
import api from "../services/api";

function Dashboard() {
  const navigate = useNavigate();

  const [user, setUser] = useState(null);
  const [error, setError] = useState("");
  const [loading, setLoading] = useState(true);

  // Profile states
  const [editing, setEditing] = useState(false);
  const [fullName, setFullName] = useState("");
  const [saving, setSaving] = useState(false);
  const [success, setSuccess] = useState("");

  // Password states
  const [changingPassword, setChangingPassword] = useState(false);
  const [currentPassword, setCurrentPassword] = useState("");
  const [newPassword, setNewPassword] = useState("");
  const [confirmPassword, setConfirmPassword] = useState("");
  const [passwordSaving, setPasswordSaving] = useState(false);
  const [passwordError, setPasswordError] = useState("");
  const [passwordSuccess, setPasswordSuccess] = useState("");

  useEffect(() => {
    const fetchProfile = async () => {
      try {
        const response = await api.get("/auth/me");
        setUser(response.data);
        setFullName(response.data.fullName);
      } catch (err) {
        localStorage.removeItem("token");
        setError("Your session has expired. Please log in again.");
      } finally {
        setLoading(false);
      }
    };

    fetchProfile();
  }, []);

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

  const handleSave = async (e) => {
    e.preventDefault();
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

  const resetPasswordForm = () => {
    setCurrentPassword("");
    setNewPassword("");
    setConfirmPassword("");
    setPasswordError("");
    setPasswordSuccess("");
    setChangingPassword(false);
  };

  const handleChangePassword = async (e) => {
    e.preventDefault();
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
        response.data || "Password changed successfully."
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

  if (loading) {
    return <div className="dashboard-container">Loading dashboard...</div>;
  }

  if (error && !user) {
    return (
      <div className="dashboard-container">
        <p className="error-message">{error}</p>
        <button onClick={() => navigate("/login")}>Go to Login</button>
      </div>
    );
  }

  if (!user) return null;

  return (
    <div className="dashboard-container">
      <header className="dashboard-header">
        <div>
          <h1>Community Issue Reporting</h1>
          <p>Welcome to your dashboard</p>
        </div>

        <button onClick={handleLogout}>Logout</button>
      </header>

      <main className="dashboard-content">
        <h2>Welcome, {user.fullName}!</h2>

        {/* Profile Management */}
        <div className="profile-card">
          <h3>Account Information</h3>

          {success && <p className="success-message">{success}</p>}
          {error && <p className="error-message">{error}</p>}

          {editing ? (
            <form onSubmit={handleSave}>
              <div>
                <label htmlFor="fullName">Full Name</label>
                <input
                  id="fullName"
                  type="text"
                  value={fullName}
                  onChange={(e) => setFullName(e.target.value)}
                  maxLength={100}
                  required
                />
              </div>

              <p><strong>Email:</strong> {user.email}</p>
              <p><strong>Role:</strong> {user.role.replaceAll("_", " ")}</p>

              <button type="submit" disabled={saving}>
                {saving ? "Saving..." : "Save Changes"}
              </button>

              <button type="button" onClick={handleCancel} disabled={saving}>
                Cancel
              </button>
            </form>
          ) : (
            <>
              <p><strong>Name:</strong> {user.fullName}</p>
              <p><strong>Email:</strong> {user.email}</p>
              <p><strong>Role:</strong> {user.role.replaceAll("_", " ")}</p>

              <button onClick={handleEdit}>Edit Profile</button>
            </>
          )}
        </div>

        {/* Password Management */}
        <div className="dashboard-card">
          <h3>Password Management</h3>
          <p>Keep your account secure by updating your password regularly.</p>

          {passwordError && (
            <p className="error-message">{passwordError}</p>
          )}

          {passwordSuccess && (
            <p className="success-message">{passwordSuccess}</p>
          )}

          {changingPassword ? (
            <form onSubmit={handleChangePassword}>
              <div>
                <label htmlFor="currentPassword">Current Password</label>
                <input
                  id="currentPassword"
                  type="password"
                  value={currentPassword}
                  onChange={(e) => setCurrentPassword(e.target.value)}
                  autoComplete="current-password"
                  required
                />
              </div>

              <div>
                <label htmlFor="newPassword">New Password</label>
                <input
                  id="newPassword"
                  type="password"
                  value={newPassword}
                  onChange={(e) => setNewPassword(e.target.value)}
                  minLength={8}
                  maxLength={72}
                  autoComplete="new-password"
                  required
                />
              </div>

              <div>
                <label htmlFor="confirmPassword">Confirm New Password</label>
                <input
                  id="confirmPassword"
                  type="password"
                  value={confirmPassword}
                  onChange={(e) => setConfirmPassword(e.target.value)}
                  minLength={8}
                  maxLength={72}
                  autoComplete="new-password"
                  required
                />
              </div>

              <button type="submit" disabled={passwordSaving}>
                {passwordSaving ? "Updating..." : "Update Password"}
              </button>

              <button
                type="button"
                onClick={resetPasswordForm}
                disabled={passwordSaving}
              >
                Cancel
              </button>
            </form>
          ) : (
            <button
              onClick={() => {
                setPasswordError("");
                setPasswordSuccess("");
                setChangingPassword(true);
              }}
            >
              Change Password
            </button>
          )}
        </div>

        <div className="dashboard-card">
          <h3>Your Dashboard</h3>
          <p>
            You are signed in successfully. Your available features will
            depend on your assigned account role.
          </p>
        </div>
      </main>
    </div>
  );
}

export default Dashboard;
