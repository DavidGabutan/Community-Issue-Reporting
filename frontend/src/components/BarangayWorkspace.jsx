import { useCallback, useEffect, useState } from "react";
import api from "../services/api";
import ReportPhotoViewer from "./ReportPhotoViewer";

const formatStatus = (status) =>
  status?.replaceAll("_", " ") || "UNKNOWN";

const formatDate = (date) =>
  date ? new Date(date).toLocaleString() : "Not available";

const availableStatuses = {
  SUBMITTED: ["UNDER_REVIEW", "REJECTED_CLOSED"],
  UNDER_REVIEW: ["ASSIGNED", "REJECTED_CLOSED"],
  ASSIGNED: ["IN_PROGRESS", "REJECTED_CLOSED"],
  IN_PROGRESS: ["RESOLVED", "REJECTED_CLOSED"],
  RESOLVED: [],
  REJECTED_CLOSED: [],
};

function BarangayWorkspace() {
  const [reports, setReports] = useState([]);
  const [maintenancePersonnel, setMaintenancePersonnel] = useState([]);

  const [categories, setCategories] = useState([]);

const initialFilters = {
  categoryId: "",
  status: "",
  fromDate: "",
  toDate: "",
  assignedPersonnelId: "",
};

const [filters, setFilters] = useState(initialFilters);
const [appliedFilters, setAppliedFilters] = useState({});

  const [selectedReportId, setSelectedReportId] = useState(null);
  const [reportDetails, setReportDetails] = useState(null);
  const [history, setHistory] = useState([]);

  const [maintenanceId, setMaintenanceId] = useState("");
  const [newStatus, setNewStatus] = useState("");
  const [remarks, setRemarks] = useState("");

  const [loading, setLoading] = useState(true);
  const [detailsLoading, setDetailsLoading] = useState(false);
  const [actionLoading, setActionLoading] = useState(false);

  const [error, setError] = useState("");
  const [success, setSuccess] = useState("");

  const loadData = useCallback(async () => {
    try {
      setLoading(true);
      setError("");
  
      const [reportResponse, personnelResponse, categoryResponse] =
        await Promise.all([
          api.get("/reports", {
            params: appliedFilters,
          }),
          api.get("/reports/maintenance-personnel"),
          api.get("/categories"),
        ]);
  
      setReports(reportResponse.data);
      setMaintenancePersonnel(personnelResponse.data);
      setCategories(categoryResponse.data);
  
    } catch (err) {
      setError(
        err.response?.data?.message ||
        "Unable to load barangay dashboard data."
      );
    } finally {
      setLoading(false);
    }
  }, [appliedFilters]);

  useEffect(() => {
    loadData();
  }, [loadData]);

  const openReport = async (reportId) => {
    try {
      setSelectedReportId(reportId);
      setDetailsLoading(true);
      setError("");
      setSuccess("");

      setReportDetails(null);
      setHistory([]);

      const [detailsResponse, historyResponse] = await Promise.all([
        api.get(`/reports/${reportId}`),
        api.get(`/reports/${reportId}/history`),
      ]);

      setReportDetails(detailsResponse.data);
      setHistory(historyResponse.data);
      setNewStatus("");
      setRemarks("");
      setMaintenanceId("");
    } catch (err) {
      setError(
        err.response?.data?.message ||
        "Unable to retrieve report details."
      );
    } finally {
      setDetailsLoading(false);
    }
  };

  const handleAssign = async (event) => {
    event.preventDefault();

    if (!maintenanceId) {
      setError("Please select maintenance personnel.");
      return;
    }

    try {
      setActionLoading(true);
      setError("");
      setSuccess("");

      const response = await api.put(
        `/reports/${selectedReportId}/assign`,
        {
          maintenancePersonnelId: Number(maintenanceId),
        }
      );

      setSuccess(response.data.message);

      await loadData();
      await openReport(selectedReportId);
    } catch (err) {
      setError(
        err.response?.data?.message ||
        "Unable to assign this report."
      );
    } finally {
      setActionLoading(false);
    }
  };

  const handleUpdateStatus = async (event) => {
    event.preventDefault();

    if (!newStatus) {
      setError("Please select a new report status.");
      return;
    }
    if (
        newStatus === "REJECTED_CLOSED" &&
        !remarks.trim()
      ) {
        setError("Please provide a reason for rejecting this report.");
        return;
      }

    try {
      setActionLoading(true);
      setError("");
      setSuccess("");

      const response = await api.put(
        `/reports/${selectedReportId}/status`,
        {
          status: newStatus,
          remarks: remarks.trim() || null,
        }
      );

      setSuccess(response.data.message);

      await loadData();
      await openReport(selectedReportId);
    } catch (err) {
      setError(
        err.response?.data?.message ||
        "Unable to update report status."
      );
    } finally {
      setActionLoading(false);
    }
  };

  const handleFilterChange = (event) => {
    const { name, value } = event.target;
  
    setFilters((previous) => ({
      ...previous,
      [name]: value,
    }));
  };
  
  const handleApplyFilters = (event) => {
    event.preventDefault();
  
    if (
      filters.fromDate &&
      filters.toDate &&
      filters.fromDate > filters.toDate
    ) {
      setError("Start date cannot be later than end date.");
      return;
    }
  
    setError("");
  
    const activeFilters = Object.fromEntries(
      Object.entries(filters).filter(
        ([, value]) => value !== ""
      )
    );
  
    setAppliedFilters(activeFilters);
  };
  
  const handleClearFilters = () => {
    setFilters(initialFilters);
    setAppliedFilters({});
    setError("");
  };

  const statusOptions = reportDetails
    ? availableStatuses[reportDetails.status] || []
    : [];

  if (loading) {
    return <div className="workspace-card">Loading barangay workspace...</div>;
  }

  return (
    <section className="barangay-workspace">
      <div className="workspace-heading">
        <div>
          <h2>Barangay Personnel Dashboard</h2>
          <p>Review, assign, and monitor community reports.</p>
        </div>

        <button type="button" onClick={loadData}>
          Refresh Reports
        </button>
      </div>

      {error && <div className="error-message">{error}</div>}
      {success && <div className="success-message">{success}</div>}

      <div className="barangay-summary">
        <div className="summary-card">
          <span>Total Reports</span>
          <strong>{reports.length}</strong>
        </div>

        <div className="summary-card">
          <span>Submitted</span>
          <strong>
            {reports.filter((r) => r.status === "SUBMITTED").length}
          </strong>
        </div>

        <div className="summary-card">
          <span>In Progress</span>
          <strong>
            {reports.filter((r) => r.status === "IN_PROGRESS").length}
          </strong>
        </div>

        <div className="summary-card">
          <span>Resolved</span>
          <strong>
            {reports.filter((r) => r.status === "RESOLVED").length}
          </strong>
        </div>
      </div>

      <div className="workspace-grid barangay-grid">
        <section className="workspace-card">
          <div className="section-heading">
            <h3>Incoming Community Reports</h3>
            <span>{reports.length} reports</span>
          </div>
          <form
  className="report-filter-form"
  onSubmit={handleApplyFilters}
>
  <h4>Filter Reports</h4>

  <div className="report-filter-grid">

    <div className="workspace-field">
      <label htmlFor="filterCategory">Category</label>

      <select
        id="filterCategory"
        name="categoryId"
        value={filters.categoryId}
        onChange={handleFilterChange}
      >
        <option value="">All Categories</option>

        {categories.map((category) => (
          <option key={category.id} value={category.id}>
            {category.categoryName}
          </option>
        ))}
      </select>
    </div>

    <div className="workspace-field">
      <label htmlFor="filterStatus">Report Status</label>

      <select
        id="filterStatus"
        name="status"
        value={filters.status}
        onChange={handleFilterChange}
      >
        <option value="">All Statuses</option>
        <option value="SUBMITTED">Submitted</option>
        <option value="UNDER_REVIEW">Under Review</option>
        <option value="ASSIGNED">Assigned</option>
        <option value="IN_PROGRESS">In Progress</option>
        <option value="RESOLVED">Resolved</option>
        <option value="REJECTED_CLOSED">Rejected / Closed</option>
      </select>
    </div>

    <div className="workspace-field">
      <label htmlFor="filterFromDate">From Date</label>

      <input
        id="filterFromDate"
        type="date"
        name="fromDate"
        value={filters.fromDate}
        onChange={handleFilterChange}
      />
    </div>

    <div className="workspace-field">
      <label htmlFor="filterToDate">To Date</label>

      <input
        id="filterToDate"
        type="date"
        name="toDate"
        value={filters.toDate}
        onChange={handleFilterChange}
      />
    </div>

    <div className="workspace-field">
      <label htmlFor="filterPersonnel">
        Assigned Personnel
      </label>

      <select
        id="filterPersonnel"
        name="assignedPersonnelId"
        value={filters.assignedPersonnelId}
        onChange={handleFilterChange}
      >
        <option value="">All Personnel</option>

        {maintenancePersonnel.map((person) => (
          <option key={person.id} value={person.id}>
            {person.fullName}
          </option>
        ))}
      </select>
    </div>

  </div>

  <div className="report-filter-actions">
    <button type="submit" className="primary-button">
      Apply Filters
    </button>

    <button
      type="button"
      className="secondary-button"
      onClick={handleClearFilters}
    >
      Clear Filters
    </button>
  </div>
</form>

          {reports.length === 0 ? (
            <p className="empty-state">No community reports available.</p>
          ) : (
            <div className="report-list">
              {reports.map((report) => (
                <article
                  className={`report-item ${
                    selectedReportId === report.id
                      ? "selected-report"
                      : ""
                  }`}
                  key={report.id}
                >
                  <div className="report-item-heading">
                    <div>
                      <h4>{report.title}</h4>
                      <p>{report.referenceNumber}</p>
                    </div>

                    <span
                      className={`status-pill status-${report.status.toLowerCase()}`}
                    >
                      {formatStatus(report.status)}
                    </span>
                  </div>

                  <p>
                    <strong>Category:</strong> {report.categoryName}
                  </p>

                  <p>
                    <strong>Submitted:</strong> {formatDate(report.createdAt)}
                  </p>

                  <button
                    type="button"
                    className="secondary-button"
                    onClick={() => openReport(report.id)}
                  >
                    View Report Details
                  </button>
                </article>
              ))}
            </div>
          )}
        </section>

        <section className="workspace-card">
          <h3>Report Management</h3>

          {!selectedReportId && (
            <p className="empty-state">
              Select a report to view its details and available actions.
            </p>
          )}

          {detailsLoading && <p>Loading report details...</p>}

          {reportDetails && (
            <div className="report-management">
              <div className="management-heading">
                <h4>{reportDetails.title}</h4>

                <span
                  className={`status-pill status-${reportDetails.status.toLowerCase()}`}
                >
                  {formatStatus(reportDetails.status)}
                </span>
              </div>

              <p>
                <strong>Reference:</strong>{" "}
                {reportDetails.referenceNumber}
              </p>

              <p>
                <strong>Resident:</strong> {reportDetails.residentName}
              </p>

              <p>
                <strong>Email:</strong> {reportDetails.residentEmail}
              </p>

              <p>
                <strong>Category:</strong> {reportDetails.categoryName}
              </p>

              <p>
                <strong>Description:</strong>
                <br />
                {reportDetails.description}
              </p>

              <div className="supporting-information-display">
                <h4>Additional Supporting Information</h4>

                    {reportDetails.additionalInformation ? (
                    <p>{reportDetails.additionalInformation}</p>
                    ) : (
                    <p className="empty-state">
                        No additional information provided by the resident.
                    </p>
                     )}
            </div>

              <ReportPhotoViewer reportId={reportDetails.id} />

              <p>
                <strong>Location:</strong> {reportDetails.addressText}
              </p>

              <p>
                <strong>Coordinates:</strong>{" "}
                {reportDetails.latitude}, {reportDetails.longitude}
              </p>

              <p>
                <strong>Assigned Personnel:</strong>{" "}
                {reportDetails.assignedPersonnel || "Not yet assigned"}
              </p>

              <p>
                <strong>Assigned At:</strong>{" "}
                {formatDate(reportDetails.assignedAt)}
              </p>

              {statusOptions.length > 0 && (
                <>
                  <div className="management-divider" />

                  <form onSubmit={handleAssign}>
                    <h4>Assign Maintenance Personnel</h4>

                    <div className="workspace-field">
                      <label htmlFor="maintenanceId">
                        Select Personnel
                      </label>

                      <select
                        id="maintenanceId"
                        value={maintenanceId}
                        onChange={(e) => setMaintenanceId(e.target.value)}
                        required
                      >
                        <option value="">Select maintenance staff</option>

                        {maintenancePersonnel.map((person) => (
                          <option key={person.id} value={person.id}>
                            {person.fullName} ({person.email})
                          </option>
                        ))}
                      </select>
                    </div>

                    <button
                      type="submit"
                      className="primary-button"
                      disabled={actionLoading || maintenancePersonnel.length === 0}
                    >
                      {actionLoading ? "Processing..." : "Assign Report"}
                    </button>

                    {maintenancePersonnel.length === 0 && (
                      <p className="empty-state">
                        No maintenance personnel accounts found.
                      </p>
                    )}
                  </form>

                  <div className="management-divider" />

                  <form onSubmit={handleUpdateStatus}>
                    <h4>Update Report Status</h4>

                    <div className="workspace-field">
                      <label htmlFor="newStatus">New Status</label>

                      <select
                        id="newStatus"
                        value={newStatus}
                        onChange={(e) => setNewStatus(e.target.value)}
                        required
                      >
                        <option value="">Select new status</option>

                        {statusOptions.map((status) => (
                          <option key={status} value={status}>
                            {formatStatus(status)}
                          </option>
                        ))}
                      </select>
                    </div>

                    <div className="workspace-field">
                      <label htmlFor="remarks">Progress Remarks</label>

                      <textarea
                        id="remarks"
                        value={remarks}
                        onChange={(e) => setRemarks(e.target.value)}
                        maxLength={2000}
                        rows={4}
                        placeholder={
                            newStatus === "REJECTED_CLOSED"
                            ? "Explain why this report is being rejected..."
                            : "Enter report progress or action taken..."
                            }
                        required={newStatus === "REJECTED_CLOSED"}
                    />   
                      
                    </div>

                    <button
                      type="submit"
                      className="primary-button"
                      disabled={actionLoading}
                    >
                      {actionLoading ? "Updating..." : "Update Status"}
                    </button>
                  </form>
                </>
              )}

              <div className="management-divider" />

              <h4>Report Status History</h4>

              {history.length === 0 ? (
                <p className="empty-state">No history available.</p>
              ) : (
                history.map((entry, index) => (
                  <div className="history-entry" key={index}>
                    <strong>
                      {entry.previousStatus
                        ? `${formatStatus(entry.previousStatus)} → `
                        : ""}
                      {formatStatus(entry.newStatus)}
                    </strong>

                    <p>Changed by: {entry.changedBy}</p>
                    <p>{entry.remarks || "No remarks provided."}</p>
                    <small>{formatDate(entry.changedAt)}</small>
                  </div>
                ))
              )}
            </div>
          )}
        </section>
      </div>
    </section>
  );
}

export default BarangayWorkspace;