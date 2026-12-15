import { useCallback, useEffect, useState } from "react";
import api from "../services/api";
import ReportPhotoViewer from "./ReportPhotoViewer";

const formatStatus = (status) =>
  status?.replaceAll("_", " ") || "UNKNOWN";

const formatDate = (date) =>
  date ? new Date(date).toLocaleString() : "Not available";

const maintenanceStatusOptions = {
  ASSIGNED: ["IN_PROGRESS"],
  IN_PROGRESS: ["RESOLVED"],
};

function MaintenanceWorkspace() {
  const [reports, setReports] = useState([]);
  const [selectedReportId, setSelectedReportId] = useState(null);
  const [reportDetails, setReportDetails] = useState(null);
  const [history, setHistory] = useState([]);

  const [newStatus, setNewStatus] = useState("");
  const [remarks, setRemarks] = useState("");
  const [selectedProgressPhoto, setSelectedProgressPhoto] = useState(null);
  const [progressPhotoPreview, setProgressPhotoPreview] = useState("");
  const [progressPhotos, setProgressPhotos] = useState([]);
  const [progressPhotoUrls, setProgressPhotoUrls] = useState({});
  const [progressPhotosLoading, setProgressPhotosLoading] = useState(false);

  const [loading, setLoading] = useState(true);
  const [detailsLoading, setDetailsLoading] = useState(false);
  const [updating, setUpdating] = useState(false);

  const [error, setError] = useState("");
  const [success, setSuccess] = useState("");

  const loadAssignedReports = useCallback(async () => {
    try {
      setLoading(true);
      setError("");

      const response = await api.get("/reports/assigned");
      setReports(response.data);
    } catch (err) {
      setError(
        err.response?.data?.message ||
        "Unable to load assigned reports."
      );
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    loadAssignedReports();
  }, [loadAssignedReports]);

  useEffect(() => {
    if (!selectedProgressPhoto) {
      setProgressPhotoPreview("");
      return;
    }
  
    const previewUrl = URL.createObjectURL(selectedProgressPhoto);
    setProgressPhotoPreview(previewUrl);
  
    return () => URL.revokeObjectURL(previewUrl);
  }, [selectedProgressPhoto]);
  
  useEffect(() => {
    return () => {
      Object.values(progressPhotoUrls).forEach((url) => {
        URL.revokeObjectURL(url);
      });
    };
  }, [progressPhotoUrls]);

  const loadProgressPhotos = async (reportId) => {
    try {
      setProgressPhotosLoading(true);
  
      const response = await api.get(
        `/reports/${reportId}/progress-photos`
      );
  
      const photos = response.data;
  
      const downloads = await Promise.all(
        photos.map(async (photo) => {
          const imageResponse = await api.get(
            `/reports/${reportId}/progress-photos/${photo.id}/content`,
            { responseType: "blob" }
          );
  
          return [
            photo.id,
            URL.createObjectURL(imageResponse.data),
          ];
        })
      );
  
      setProgressPhotos(photos);
      setProgressPhotoUrls(Object.fromEntries(downloads));
  
    } catch (err) {
      setError(
        err.response?.data?.message ||
        "Unable to load progress photos."
      );
    } finally {
      setProgressPhotosLoading(false);
    }
  };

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
      setSelectedProgressPhoto(null);

        await loadProgressPhotos(reportId);
    } catch (err) {
      setError(
        err.response?.data?.message ||
        "Unable to load report details."
      );
    } finally {
      setDetailsLoading(false);
    }
  };

  const handleProgressPhotoChange = (event) => {
    setError("");
  
    const file = event.target.files?.[0];
  
    if (!file) {
      setSelectedProgressPhoto(null);
      return;
    }
  
    const allowedTypes = ["image/jpeg", "image/png"];
    const maxSize = 5 * 1024 * 1024;
  
    if (!allowedTypes.includes(file.type)) {
      setError("Only JPG, JPEG, and PNG images are allowed.");
      event.target.value = "";
      setSelectedProgressPhoto(null);
      return;
    }
  
    if (file.size > maxSize) {
      setError("Progress photo must not exceed 5 MB.");
      event.target.value = "";
      setSelectedProgressPhoto(null);
      return;
    }
  
    setSelectedProgressPhoto(file);
  };

  const handleUpdateStatus = async (event) => {
    event.preventDefault();

    if (!newStatus) {
      setError("Please select a new status.");
      return;
    }

    if (!remarks.trim()) {
      setError("Please enter your progress remarks.");
      return;
    }

    try {
      setUpdating(true);
      setError("");
      setSuccess("");

      let response;

if (selectedProgressPhoto) {
  const payload = new FormData();

  payload.append("status", newStatus);
  payload.append("remarks", remarks.trim());
  payload.append("photo", selectedProgressPhoto);

  response = await api.put(
    `/reports/${selectedReportId}/status-with-photo`,
    payload
  );
} else {
  response = await api.put(
    `/reports/${selectedReportId}/status`,
    {
      status: newStatus,
      remarks: remarks.trim(),
    }
  );
}

      setSuccess(response.data.message);
      setSelectedProgressPhoto(null);

      await loadAssignedReports();
      await openReport(selectedReportId);
    } catch (err) {
      setError(
        err.response?.data?.message ||
        "Unable to update the report."
      );
    } finally {
      setUpdating(false);
    }
  };

  const statusOptions = reportDetails
    ? maintenanceStatusOptions[reportDetails.status] || []
    : [];

  if (loading) {
    return (
      <div className="workspace-card">
        Loading maintenance workspace...
      </div>
    );
  }

  return (
    <section className="maintenance-workspace">
      <div className="workspace-heading">
        <div>
          <h2>Maintenance Personnel Dashboard</h2>
          <p>View assigned reports and update repair progress.</p>
        </div>

        <button type="button" onClick={loadAssignedReports}>
          Refresh Reports
        </button>
      </div>

      {error && <div className="error-message">{error}</div>}
      {success && <div className="success-message">{success}</div>}

      <div className="barangay-summary">
        <div className="summary-card">
          <span>Assigned Reports</span>
          <strong>{reports.length}</strong>
        </div>

        <div className="summary-card">
          <span>Assigned</span>
          <strong>
            {reports.filter((r) => r.status === "ASSIGNED").length}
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
            <h3>My Assigned Reports</h3>
            <span>{reports.length} reports</span>
          </div>

          {reports.length === 0 ? (
            <p className="empty-state">
              No reports have been assigned to you.
            </p>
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
                    <strong>Location:</strong> {report.addressText}
                  </p>

                  <button
                    type="button"
                    className="secondary-button"
                    onClick={() => openReport(report.id)}
                  >
                    View Assigned Report
                  </button>
                </article>
              ))}
            </div>
          )}
        </section>

        <section className="workspace-card">
          <h3>Maintenance Work Details</h3>

          {!selectedReportId && (
            <p className="empty-state">
              Select an assigned report to view its details.
            </p>
          )}

          {detailsLoading && <p>Loading report information...</p>}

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
                <strong>Assigned By:</strong>{" "}
                {reportDetails.assignedBy || "Not available"}
              </p>

              <p>
                <strong>Assigned At:</strong>{" "}
                {formatDate(reportDetails.assignedAt)}
              </p>

              <div className="management-divider" />

              {statusOptions.length > 0 ? (
                <form onSubmit={handleUpdateStatus}>
                  <h4>Update Work Progress</h4>

                  <div className="workspace-field">
                    <label htmlFor="maintenanceNewStatus">
                      New Status
                    </label>

                    <select
                      id="maintenanceNewStatus"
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
                    <label htmlFor="maintenanceRemarks">
                      Progress Remarks
                    </label>

                    <textarea
                      id="maintenanceRemarks"
                      value={remarks}
                      onChange={(e) => setRemarks(e.target.value)}
                      maxLength={2000}
                      rows={4}
                      placeholder="Describe the work performed..."
                      required
                    />
                  </div>

                  <div className="workspace-field">
  <label htmlFor="maintenanceProgressPhoto">
    Progress Photo (Optional)
  </label>

  <p className="field-description">
    Attach a photo showing the current repair or maintenance work.
    JPG and PNG only, maximum 5 MB.
  </p>

  <input
    id="maintenanceProgressPhoto"
    type="file"
    accept="image/jpeg,image/png"
    onChange={handleProgressPhotoChange}
  />

  {progressPhotoPreview && (
    <div className="progress-photo-preview">
      <img
        src={progressPhotoPreview}
        alt="Selected progress photo preview"
      />

      <button
        type="button"
        className="secondary-button"
        onClick={() => {
          setSelectedProgressPhoto(null);
          setError("");
        }}
      >
        Remove Photo
      </button>
    </div>
  )}
</div>

                  <button
                    type="submit"
                    className="primary-button"
                    disabled={updating}
                  >
                    {updating ? "Updating..." : "Submit Progress Update"}
                  </button>
                </form>
              ) : (
                <p className="success-message">
                  This report has no remaining status updates available.
                </p>
              )}

              <div className="management-divider" />

              <h4>Work Progress History</h4>

              {history.length === 0 ? (
                <p className="empty-state">
                  No progress history available.
                </p>
              ) : (
                history.map((entry, index) => (
                  <div className="history-entry" key={index}>
                    <strong>
                      {entry.previousStatus
                        ? `${formatStatus(entry.previousStatus)} → `
                        : ""}
                      {formatStatus(entry.newStatus)}
                    </strong>

                    <p>Updated by: {entry.changedBy}</p>
                    <p>{entry.remarks || "No remarks provided."}</p>
                    <small>{formatDate(entry.changedAt)}</small>
                  </div>
                ))
              )}
                <div className="management-divider" />

<h4>Progress Photos</h4>

{progressPhotosLoading ? (
  <p>Loading progress photos...</p>
) : progressPhotos.length === 0 ? (
  <p className="empty-state">
    No progress photos have been uploaded for this report.
  </p>
) : (
  <div className="progress-photo-gallery">
    {progressPhotos.map((photo) => (
      <article className="progress-photo-card" key={photo.id}>
        {progressPhotoUrls[photo.id] ? (
          <a
            href={progressPhotoUrls[photo.id]}
            target="_blank"
            rel="noopener noreferrer"
          >
            <img
              src={progressPhotoUrls[photo.id]}
              alt={photo.originalFileName}
            />
          </a>
        ) : (
          <p>Image unavailable.</p>
        )}

        <div className="progress-photo-info">
          <strong>{photo.originalFileName}</strong>

          <p>
            <strong>Status:</strong>{" "}
            {formatStatus(photo.status)}
          </p>

          <p>
            <strong>Uploaded by:</strong>{" "}
            {photo.uploadedBy}
          </p>

          <p>
            <strong>Remarks:</strong>{" "}
            {photo.remarks || "No remarks"}
          </p>

          <small>{formatDate(photo.uploadedAt)}</small>
        </div>
      </article>
    ))}
  </div>
)}

            </div>
          )}
        </section>
      </div>
    </section>
  );
}

export default MaintenanceWorkspace;