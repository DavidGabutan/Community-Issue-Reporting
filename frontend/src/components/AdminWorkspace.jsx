import { useCallback, useEffect, useState } from "react";
import api from "../services/api";

const roles = [
  "RESIDENT",
  "BARANGAY_PERSONNEL",
  "MAINTENANCE_PERSONNEL",
  "ADMIN",
];

function formatRole(role) {
  return role.replaceAll("_", " ");
}

function formatDate(date) {
  return date ? new Date(date).toLocaleString() : "Not available";
}

function AdminWorkspace({ currentUser }) {
  const [users, setUsers] = useState([]);
  const [roleDrafts, setRoleDrafts] = useState({});
  const [loading, setLoading] = useState(true);
  const [updatingId, setUpdatingId] = useState(null);
  const [categories, setCategories] = useState([]);
  const [statistics, setStatistics] = useState(null);
  const [statisticsLoading, setStatisticsLoading] = useState(true);
  const [statisticsError, setStatisticsError] = useState("");

const [categoryForm, setCategoryForm] = useState({
  categoryName: "",
  description: "",
});

const [editingCategoryId, setEditingCategoryId] = useState(null);
const [categorySaving, setCategorySaving] = useState(false);
const [categoryUpdatingId, setCategoryUpdatingId] = useState(null);

const [categoryLoading, setCategoryLoading] = useState(true);
const [categoryError, setCategoryError] = useState("");
const [categorySuccess, setCategorySuccess] = useState("");

  const [error, setError] = useState("");
  const [success, setSuccess] = useState("");

  const loadUsers = useCallback(async () => {
    try {
      setLoading(true);
      setError("");

      const response = await api.get("/admin/users");

      setUsers(response.data);

      const drafts = Object.fromEntries(
        response.data.map((user) => [user.id, user.role])
      );

      setRoleDrafts(drafts);
    } catch (err) {
      setError(
        err.response?.data?.message ||
        "Unable to retrieve registered user accounts."
      );
    } finally {
      setLoading(false);
    }
  }, []);

  const loadStatistics = useCallback(async () => {
    try {
      setStatisticsLoading(true);
      setStatisticsError("");
  
      const response = await api.get("/reports/statistics");
  
      setStatistics(response.data);
    } catch (err) {
      setStatisticsError(
        err.response?.data?.message ||
        "Unable to load report statistics."
      );
    } finally {
      setStatisticsLoading(false);
    }
  }, []);

  const loadCategories = useCallback(async () => {
    try {
      setCategoryLoading(true);
      setCategoryError("");
  
      const response = await api.get("/categories/admin");
      setCategories(response.data);
    } catch (err) {
      setCategoryError(
        err.response?.data?.message ||
        "Unable to retrieve issue categories."
      );
    } finally {
      setCategoryLoading(false);
    }
  }, []);

  useEffect(() => {
    loadUsers();
  }, [loadUsers]);

  useEffect(() => {
    loadStatistics();
  }, [loadStatistics]);

  useEffect(() => {
    loadCategories();
  }, [loadCategories]);

  const handleRoleChange = (userId, role) => {
    setRoleDrafts((previous) => ({
      ...previous,
      [userId]: role,
    }));

    setSuccess("");
    setError("");
  };

  const handleUpdateRole = async (userId) => {
    const selectedRole = roleDrafts[userId];
    const existingUser = users.find((user) => user.id === userId);

    if (!existingUser || !selectedRole) {
      return;
    }

    if (selectedRole === existingUser.role) {
      setError("Please select a different role.");
      return;
    }

    if (userId === currentUser.id) {
      setError("You cannot change your own administrator role here.");
      return;
    }

    try {
      setUpdatingId(userId);
      setError("");
      setSuccess("");

      const response = await api.put(
        `/admin/users/${userId}/role`,
        { role: selectedRole }
      );

      setUsers((previous) =>
        previous.map((user) =>
          user.id === userId ? response.data : user
        )
      );

      setSuccess(
        `${response.data.fullName}'s role was updated to ${formatRole(response.data.role)}.`
      );
    } catch (err) {
      setError(
        err.response?.data?.message ||
        "Unable to update the selected user's role."
      );

      setRoleDrafts((previous) => ({
        ...previous,
        [userId]: existingUser.role,
      }));
    } finally {
      setUpdatingId(null);
    }
  };

  const handleCategoryInputChange = (event) => {
    const { name, value } = event.target;
  
    setCategoryForm((previous) => ({
      ...previous,
      [name]: value,
    }));
  };
  
  const handleEditCategory = (category) => {
    setEditingCategoryId(category.id);
  
    setCategoryForm({
      categoryName: category.categoryName,
      description: category.description || "",
    });
  
    setCategoryError("");
    setCategorySuccess("");
  };
  
  const handleCancelCategoryEdit = () => {
    setEditingCategoryId(null);
  
    setCategoryForm({
      categoryName: "",
      description: "",
    });
  
    setCategoryError("");
  };
  
  const handleSaveCategory = async (event) => {
    event.preventDefault();
  
    if (!categoryForm.categoryName.trim()) {
      setCategoryError("Category name is required.");
      return;
    }
  
    try {
      setCategorySaving(true);
      setCategoryError("");
      setCategorySuccess("");
  
      if (editingCategoryId) {
        const response = await api.put(
          `/categories/${editingCategoryId}`,
          {
            categoryName: categoryForm.categoryName.trim(),
            description: categoryForm.description.trim(),
          }
        );
  
        setCategorySuccess("Category updated successfully.");
      } else {
        await api.post("/categories", {
          categoryName: categoryForm.categoryName.trim(),
          description: categoryForm.description.trim(),
        });
  
        setCategorySuccess("Category created successfully.");
      }
  
      setCategoryForm({
        categoryName: "",
        description: "",
      });
  
      setEditingCategoryId(null);
  
      await loadCategories();
  
    } catch (err) {
      setCategoryError(
        err.response?.data?.message ||
        "Unable to save the category."
      );
    } finally {
      setCategorySaving(false);
    }
  };
  
  const handleToggleCategory = async (category) => {
    try {
      setCategoryUpdatingId(category.id);
      setCategoryError("");
      setCategorySuccess("");
  
      const response = await api.patch(
        `/categories/${category.id}/status`,
        {
          active: !category.active,
        }
      );
  
      setCategories((previous) =>
        previous.map((item) =>
          item.id === category.id ? response.data : item
        )
      );
  
      setCategorySuccess(
        response.data.active
          ? "Category activated successfully."
          : "Category deactivated successfully."
      );
  
    } catch (err) {
      setCategoryError(
        err.response?.data?.message ||
        "Unable to update category status."
      );
    } finally {
      setCategoryUpdatingId(null);
    }
  };

  const roleCount = (role) =>
    users.filter((user) => user.role === role).length;

  const statusMaximum = Math.max(
    1,
    ...(statistics?.statusCounts || []).map((item) => item.count)
  );
  
  const categoryMaximum = Math.max(
    1,
    ...(statistics?.categoryCounts || []).map((item) => item.count)
  );
  
  const formatStatusLabel = (status) =>
    status.replaceAll("_", " ");



  if (loading) {
    return (
      <div className="workspace-card">
        Loading administrator dashboard...
      </div>
    );
  }

  return (
    <section className="admin-workspace">
      <div className="workspace-heading">
        <div>
          <h2>Administrator Dashboard</h2>
          <p>Manage registered accounts and their assigned roles.</p>
        </div>

        <button type="button" onClick={loadUsers}>
          Refresh Users
        </button>
      </div>

      {error && <div className="error-message">{error}</div>}
      {success && <div className="success-message">{success}</div>}

      <div className="barangay-summary">
        <div className="summary-card">
          <span>Total Users</span>
          <strong>{users.length}</strong>
        </div>

        <div className="summary-card">
          <span>Residents</span>
          <strong>{roleCount("RESIDENT")}</strong>
        </div>

        <div className="summary-card">
          <span>Barangay Personnel</span>
          <strong>{roleCount("BARANGAY_PERSONNEL")}</strong>
        </div>

        <div className="summary-card">
          <span>Maintenance Personnel</span>
          <strong>{roleCount("MAINTENANCE_PERSONNEL")}</strong>
        </div>
        <div className="summary-card">
            <span>Administrators</span>
            <strong>{roleCount("ADMIN")}</strong>
        </div>
      </div>

      <section className="workspace-card admin-statistics-card">
  <div className="section-heading">
    <div>
      <h3>Community Report Statistics</h3>
      <p>Overview of submitted community issues.</p>
    </div>

    <button
      type="button"
      onClick={loadStatistics}
      disabled={statisticsLoading}
    >
      {statisticsLoading ? "Refreshing..." : "Refresh Statistics"}
    </button>
  </div>

  {statisticsError && (
    <div className="error-message">{statisticsError}</div>
  )}

  {statisticsLoading ? (
    <p className="empty-state">Loading report statistics...</p>
  ) : statistics ? (
    <>
      <div className="statistics-total-card">
        <span>Total Community Reports</span>
        <strong>{statistics.totalReports}</strong>
        <small>Reports recorded in the system</small>
      </div>

      <div className="statistics-chart-grid">

        {/* Reports grouped by status */}
        <div className="statistics-chart-panel">
          <h4>Reports by Status</h4>

          {statistics.statusCounts.length === 0 ? (
            <p className="empty-state">No status data available.</p>
          ) : (
            statistics.statusCounts.map((item) => (
              <div className="statistics-bar-item" key={item.status}>
                <div className="statistics-bar-heading">
                  <span>{formatStatusLabel(item.status)}</span>
                  <strong>{item.count}</strong>
                </div>

                <div
                  className="statistics-bar-track"
                  role="img"
                  aria-label={`${formatStatusLabel(item.status)}: ${item.count} reports`}
                >
                  <div
                    className="statistics-bar status-stat-bar"
                    style={{
                      width: `${(item.count / statusMaximum) * 100}%`,
                    }}
                  />
                </div>
              </div>
            ))
          )}
        </div>

        {/* Reports grouped by category */}
        <div className="statistics-chart-panel">
          <h4>Reports by Category</h4>

          {statistics.categoryCounts.length === 0 ? (
            <p className="empty-state">No category data available.</p>
          ) : (
            statistics.categoryCounts.map((item) => (
              <div className="statistics-bar-item" key={item.categoryName}>
                <div className="statistics-bar-heading">
                  <span>{item.categoryName}</span>
                  <strong>{item.count}</strong>
                </div>

                <div
                  className="statistics-bar-track"
                  role="img"
                  aria-label={`${item.categoryName}: ${item.count} reports`}
                >
                  <div
                    className="statistics-bar category-stat-bar"
                    style={{
                      width: `${(item.count / categoryMaximum) * 100}%`,
                    }}
                  />
                </div>
              </div>
            ))
          )}
        </div>

      </div>
    </>
  ) : (
    <p className="empty-state">No statistics available.</p>
  )}
</section>
      
      <section className="workspace-card admin-category-card">
  <div className="section-heading">
    <div>
      <h3>Issue Category Management</h3>
      <p>
        Create, edit, activate, and deactivate report categories.
      </p>
    </div>

    <button
      type="button"
      onClick={loadCategories}
      disabled={categoryLoading}
    >
      Refresh Categories
    </button>
  </div>

  {categoryError && (
    <div className="error-message">{categoryError}</div>
  )}

  {categorySuccess && (
    <div className="success-message">{categorySuccess}</div>
  )}

  <form onSubmit={handleSaveCategory}>
    <h4>
      {editingCategoryId ? "Edit Category" : "Add New Category"}
    </h4>

    <div className="workspace-field">
      <label htmlFor="categoryName">Category Name</label>

      <input
        id="categoryName"
        name="categoryName"
        value={categoryForm.categoryName}
        onChange={handleCategoryInputChange}
        maxLength={100}
        placeholder="Enter category name"
        required
      />
    </div>

    <div className="workspace-field">
      <label htmlFor="categoryDescription">Description</label>

      <textarea
        id="categoryDescription"
        name="description"
        value={categoryForm.description}
        onChange={handleCategoryInputChange}
        maxLength={500}
        rows={3}
        placeholder="Describe this issue category..."
      />
    </div>

    <div className="category-form-actions">
      <button
        type="submit"
        className="primary-button"
        disabled={categorySaving}
      >
        {categorySaving
          ? "Saving..."
          : editingCategoryId
          ? "Save Changes"
          : "Add Category"}
      </button>

      {editingCategoryId && (
        <button
          type="button"
          className="secondary-button"
          onClick={handleCancelCategoryEdit}
        >
          Cancel
        </button>
      )}
    </div>
  </form>

  <div className="management-divider" />

  <h4>Existing Categories</h4>

  {categoryLoading ? (
    <p>Loading categories...</p>
  ) : categories.length === 0 ? (
    <p className="empty-state">No categories found.</p>
  ) : (
    <div className="admin-table-wrapper">
      <table className="admin-user-table">
        <thead>
          <tr>
            <th>Category</th>
            <th>Description</th>
            <th>Status</th>
            <th>Actions</th>
          </tr>
        </thead>

        <tbody>
          {categories.map((category) => (
            <tr key={category.id}>
              <td>
                <strong>{category.categoryName}</strong>
              </td>

              <td>
                {category.description || "No description"}
              </td>

              <td>
                <span
                  className={`admin-role-label ${
                    category.active
                      ? "category-active"
                      : "category-inactive"
                  }`}
                >
                  {category.active ? "Active" : "Inactive"}
                </span>
              </td>

              <td>
                <div className="admin-category-actions">
                  <button
                    type="button"
                    className="secondary-button"
                    onClick={() => handleEditCategory(category)}
                  >
                    Edit
                  </button>

                  <button
                    type="button"
                    className="primary-button"
                    onClick={() => handleToggleCategory(category)}
                    disabled={categoryUpdatingId === category.id}
                  >
                    {categoryUpdatingId === category.id
                      ? "Updating..."
                      : category.active
                      ? "Deactivate"
                      : "Activate"}
                  </button>
                </div>
              </td>
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  )}
</section>

      <section className="workspace-card admin-user-card">
        <div className="section-heading">
          <div>
            <h3>Registered User Accounts</h3>
            <p>View accounts and manage assigned user roles.</p>
          </div>

          <span>{users.length} accounts</span>
        </div>

        {users.length === 0 ? (
          <p className="empty-state">No registered accounts found.</p>
        ) : (
          <div className="admin-table-wrapper">
            <table className="admin-user-table">
              <thead>
                <tr>
                  <th>Account</th>
                  <th>Email Address</th>
                  <th>Current Role</th>
                  <th>Manage Role</th>
                  <th>Registered</th>
                </tr>
              </thead>

              <tbody>
                {users.map((user) => {
                  const isCurrentUser = user.id === currentUser.id;

                  return (
                    <tr key={user.id}>
                      <td>
                        <strong>{user.fullName}</strong>
                        <small>Account #{user.id}</small>
                        {isCurrentUser && (
                          <span className="admin-self-label">
                            Your account
                          </span>
                        )}
                      </td>

                      <td>{user.email}</td>

                      <td>
                        <span className="admin-role-label">
                          {formatRole(user.role)}
                        </span>
                      </td>

                      <td>
                        <div className="admin-role-controls">
                          <select
                            aria-label={`Role for ${user.fullName}`}
                            value={roleDrafts[user.id] || user.role}
                            onChange={(event) =>
                              handleRoleChange(user.id, event.target.value)
                            }
                            disabled={isCurrentUser || updatingId === user.id}
                          >
                            {roles.map((role) => (
                              <option key={role} value={role}>
                                {formatRole(role)}
                              </option>
                            ))}
                          </select>

                          <button
                            type="button"
                            className="primary-button admin-save-button"
                            onClick={() => handleUpdateRole(user.id)}
                            disabled={
                              isCurrentUser ||
                              updatingId === user.id ||
                              roleDrafts[user.id] === user.role
                            }
                          >
                            {updatingId === user.id ? "Saving..." : "Save"}
                          </button>
                        </div>
                      </td>

                      <td>{formatDate(user.createdAt)}</td>
                    </tr>
                  );
                })}
              </tbody>
            </table>
          </div>
        )}
      </section>
    </section>
  );
}

export default AdminWorkspace;