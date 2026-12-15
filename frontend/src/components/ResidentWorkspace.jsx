import { useCallback, useEffect, useRef, useState } from "react";
import api from "../services/api";
import LocationPicker from "./LocationPicker";

const initialForm = {
  categoryId: "",
  title: "",
  description: "",
  latitude: "",
  longitude: "",
  addressText: "",
};


function formatStatus(status) {
  return status?.replaceAll("_", " ") || "UNKNOWN";
}

function formatDate(date) {
  return date ? new Date(date).toLocaleString() : "Not available";
}

function ResidentWorkspace() {
  const [categories, setCategories] = useState([]);
  const [reports, setReports] = useState([]);
  const [notifications, setNotifications] = useState([]);

  const [formData, setFormData] = useState(initialForm);

  const [selectedPhoto, setSelectedPhoto] = useState(null);
  const [photoPreview, setPhotoPreview] = useState("");
  const photoInputRef = useRef(null);
  const [expandedReport, setExpandedReport] = useState(null);
  const [history, setHistory] = useState({});
  const [historyLoading, setHistoryLoading] = useState(false);

  const [loading, setLoading] = useState(true);
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState("");
  const [success, setSuccess] = useState("");

  const [addressLookupMessage, setAddressLookupMessage] = useState("");

  const [supportingInfoReportId, setSupportingInfoReportId] = useState(null);
  const [supportingInfoValues, setSupportingInfoValues] = useState({});
  const [supportingInfoLoadingId, setSupportingInfoLoadingId] = useState(null);
  const [supportingInfoSavingId, setSupportingInfoSavingId] = useState(null);
  const [supportingInfoFeedback, setSupportingInfoFeedback] = useState({});

  const loadData = useCallback(async () => {
    try {
      setLoading(true);
      setError("");

      const [categoryResponse, reportResponse, notificationResponse] =
        await Promise.all([
          api.get("/categories"),
          api.get("/reports/my"),
          api.get("/notifications"),
        ]);

      setCategories(categoryResponse.data);
      setReports(reportResponse.data);
      setNotifications(notificationResponse.data);
    } catch (err) {
      setError(
        err.response?.data?.message ||
        "Unable to load your dashboard information."
      );
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    loadData();
  }, [loadData]);
  useEffect(() => {
    const latitude = Number(formData.latitude);
    const longitude = Number(formData.longitude);
  
    if (
      !formData.latitude ||
      !formData.longitude ||
      !Number.isFinite(latitude) ||
      !Number.isFinite(longitude) ||
      latitude < -90 ||
      latitude > 90 ||
      longitude < -180 ||
      longitude > 180
    ) {
      return;
    }
  
    let cancelled = false;
  
    const timeout = setTimeout(async () => {
      setAddressLookupMessage("Finding address...");
  
      try {
        const response = await api.get("/location/reverse-geocode", {
          params: {
            latitude,
            longitude,
          },
        });
  
        if (cancelled) return;
  
        setFormData((previous) => ({
          ...previous,
          addressText: response.data.address,
        }));
  
        setAddressLookupMessage("Address found successfully.");
      } catch (err) {
        if (!cancelled) {
          setAddressLookupMessage(
            "Unable to find the address automatically. You can enter it manually."
          );
        }
      }
    }, 500);
  
    return () => {
      cancelled = true;
      clearTimeout(timeout);
    };
  }, [formData.latitude, formData.longitude]);
  useEffect(() => {
    if (!selectedPhoto) {
      setPhotoPreview("");
      return;
    }
  
    const previewUrl = URL.createObjectURL(selectedPhoto);
    setPhotoPreview(previewUrl);
  
    return () => URL.revokeObjectURL(previewUrl);
  }, [selectedPhoto]);

  const handleInputChange = (event) => {
    const { name, value } = event.target;

    setFormData((previous) => ({
      ...previous,
      [name]: value,
    }));
  };
  const handlePhotoChange = (event) => {
    setError("");
  
    const file = event.target.files?.[0];
  
    if (!file) return;
  
    const allowedTypes = ["image/jpeg", "image/png"];
    const maxSize = 5 * 1024 * 1024;
  
    if (!allowedTypes.includes(file.type)) {
      setError("Only JPG, JPEG, and PNG images are allowed.");
      event.target.value = "";
      return;
    }
  
    if (file.size > maxSize) {
      setError("Photo must not exceed 5 MB.");
      event.target.value = "";
      return;
    }
  
    setSelectedPhoto(file);
  };
  
  const handleRemovePhoto = () => {
    setSelectedPhoto(null);
  
    if (photoInputRef.current) {
      photoInputRef.current.value = "";
    }
  };

  const handleUseLocation = () => {
    setError("");

    if (!navigator.geolocation) {
      setError("Your browser does not support location detection.");
      return;
    }

    navigator.geolocation.getCurrentPosition(
      (position) => {
        setFormData((previous) => ({
          ...previous,
          latitude: position.coords.latitude.toFixed(7),
          longitude: position.coords.longitude.toFixed(7),
        }));

        setSuccess("Your current coordinates were captured.");
      },
      () => {
        setError(
          "Unable to get your location. Please enter the coordinates manually."
        );
      },
      {
        enableHighAccuracy: true,
        timeout: 10000,
        maximumAge: 0,
      }
    );
  };

  const handleSubmitReport = async (event) => {
    event.preventDefault();

    setError("");
    setSuccess("");

    if (!formData.categoryId) {
      setError("Please select a report category.");
      return;
    }

    if (!formData.addressText.trim()) {
      setError("Please enter the report location.");
      return;
    }

    if (
      !Number.isFinite(Number(formData.latitude)) ||
      Number(formData.latitude) < -90 ||
      Number(formData.latitude) > 90
    ) {
      setError("Please enter a valid latitude.");
      return;
    }

    if (
      !Number.isFinite(Number(formData.longitude)) ||
      Number(formData.longitude) < -180 ||
      Number(formData.longitude) > 180
    ) {
      setError("Please enter a valid longitude.");
      return;
    }

    try {
      setSubmitting(true);

      const payload = new FormData();

    payload.append("categoryId", String(Number(formData.categoryId)));
    payload.append("title", formData.title.trim());
    payload.append("description", formData.description.trim());
    payload.append("latitude", String(Number(formData.latitude)));
    payload.append("longitude", String(Number(formData.longitude)));
    payload.append("addressText", formData.addressText.trim());

    if (selectedPhoto) {
    payload.append("photo", selectedPhoto);
    }

    const response = await api.post("/reports", payload);

    setSuccess(
        `${response.data.message} Reference: ${response.data.referenceNumber}`
      );
      
      // Reset the report form
      setFormData(initialForm);
      
      // Clear the selected photo
      setSelectedPhoto(null);
      
      if (photoInputRef.current) {
        photoInputRef.current.value = "";
      }
      
      // Refresh the resident's report list
      await loadData();
    } catch (err) {
      setError(
        err.response?.data?.message ||
        "Unable to submit your report. Please try again."
      );
    } finally {
      setSubmitting(false);
    }
  };

  const handleToggleHistory = async (reportId) => {
    if (expandedReport === reportId) {
      setExpandedReport(null);
      return;
    }

    setExpandedReport(reportId);

    if (history[reportId]) {
      return;
    }

    try {
      setHistoryLoading(true);

      const response = await api.get(`/reports/${reportId}/history`);

      setHistory((previous) => ({
        ...previous,
        [reportId]: response.data,
      }));
    } catch (err) {
      setError(
        err.response?.data?.message ||
        "Unable to retrieve report history."
      );
    } finally {
      setHistoryLoading(false);
    }
  };

  const handleToggleSupportingInformation = async (report) => {
    if (supportingInfoReportId === report.id) {
      setSupportingInfoReportId(null);
      return;
    }
  
    setSupportingInfoReportId(report.id);
    setSupportingInfoLoadingId(report.id);
  
    setSupportingInfoFeedback((previous) => ({
      ...previous,
      [report.id]: { error: "", success: "" },
    }));
  
    try {
      const response = await api.get(
        `/reports/${report.id}/supporting-information`
      );
  
      setSupportingInfoValues((previous) => ({
        ...previous,
        [report.id]: response.data.additionalInformation || "",
      }));
    } catch (err) {
      setSupportingInfoFeedback((previous) => ({
        ...previous,
        [report.id]: {
          error:
            err.response?.data?.message ||
            "Unable to retrieve supporting information.",
          success: "",
        },
      }));
    } finally {
      setSupportingInfoLoadingId(null);
    }
  };
  
  const handleSupportingInfoChange = (reportId, value) => {
    setSupportingInfoValues((previous) => ({
      ...previous,
      [reportId]: value,
    }));
  };
  
  const handleSaveSupportingInformation = async (event, report) => {
    event.preventDefault();
  
    const value = supportingInfoValues[report.id] || "";
  
    if (!value.trim()) {
      setSupportingInfoFeedback((previous) => ({
        ...previous,
        [report.id]: {
          error: "Please enter supporting information.",
          success: "",
        },
      }));
      return;
    }
  
    if (value.trim().length > 2000) {
      return;
    }
  
    try {
      setSupportingInfoSavingId(report.id);
  
      const response = await api.put(
        `/reports/${report.id}/supporting-information`,
        {
          additionalInformation: value.trim(),
        }
      );
  
      setSupportingInfoValues((previous) => ({
        ...previous,
        [report.id]: response.data.additionalInformation,
      }));
  
      setSupportingInfoFeedback((previous) => ({
        ...previous,
        [report.id]: {
          error: "",
          success: response.data.message,
        },
      }));
    } catch (err) {
      setSupportingInfoFeedback((previous) => ({
        ...previous,
        [report.id]: {
          error:
            err.response?.data?.message ||
            "Unable to save supporting information.",
          success: "",
        },
      }));
    } finally {
      setSupportingInfoSavingId(null);
    }
  };

  if (loading) {
    return <div className="workspace-card">Loading your reports...</div>;
  }

  return (
    <section className="resident-workspace">
      <div className="workspace-heading">
        <div>
          <h2>Resident Dashboard</h2>
          <p>Submit community concerns and monitor their progress.</p>
        </div>

        <button type="button" onClick={loadData}>
          Refresh Data
        </button>
      </div>

      {error && <div className="error-message">{error}</div>}
      {success && <div className="success-message">{success}</div>}

      <div className="workspace-grid">
      <section className="workspace-card" id="report-submission">
          <h3>Submit a Community Report</h3>

          <form onSubmit={handleSubmitReport}>
            <div className="workspace-field">
              <label htmlFor="categoryId">Report Category</label>

              <select
                id="categoryId"
                name="categoryId"
                value={formData.categoryId}
                onChange={handleInputChange}
                required
              >
                <option value="">Select a category</option>

                {categories.map((category) => (
                  <option key={category.id} value={category.id}>
                    {category.categoryName}
                  </option>
                ))}
              </select>
            </div>

            <div className="workspace-field">
              <label htmlFor="title">Report Title</label>

              <input
                id="title"
                name="title"
                value={formData.title}
                onChange={handleInputChange}
                maxLength={150}
                placeholder="Enter a short report title"
                required
              />
            </div>

            <div className="workspace-field">
              <label htmlFor="description">Description</label>

              <textarea
                id="description"
                name="description"
                value={formData.description}
                onChange={handleInputChange}
                maxLength={5000}
                rows={4}
                placeholder="Describe the community issue..."
                required
              />
            </div>

            <div className="workspace-field photo-upload-field">
  <label htmlFor="reportPhoto">
    Supporting Photo (Optional)
  </label>

  <p className="photo-upload-description">
    Attach a photo that helps explain the community issue.
    JPG and PNG only, maximum 5 MB.
  </p>

  <input
    ref={photoInputRef}
    id="reportPhoto"
    type="file"
    accept="image/jpeg,image/png"
    onChange={handlePhotoChange}
  />

  {photoPreview && (
    <div className="photo-preview">
      <img
        src={photoPreview}
        alt="Selected report attachment preview"
      />

      <div className="photo-preview-info">
        <span>{selectedPhoto?.name}</span>

        <button
          type="button"
          className="secondary-button"
          onClick={handleRemovePhoto}
        >
          Remove Photo
        </button>
      </div>
    </div>
  )}
</div>

            <div className="location-heading">
              <h4>Report Location</h4>

              <button
                type="button"
                className="secondary-button"
                onClick={handleUseLocation}
              >
                Use My Current Location
              </button>
            </div>

            <LocationPicker
            latitude={formData.latitude}
            longitude={formData.longitude}
            onLocationSelect={({ latitude, longitude }) => {
                setFormData((previous) => ({
                    ...previous,
                    latitude: String(latitude),
                    longitude: String(longitude),
                    }));
                }}
            />

            <div className="workspace-form-grid">
              <div className="workspace-field">
                <label htmlFor="latitude">Latitude</label>

                <input
                  id="latitude"
                  name="latitude"
                  type="number"
                  step="any"
                  min="-90"
                  max="90"
                  value={formData.latitude}
                  onChange={handleInputChange}
                  placeholder="e.g. 10.3157"
                  required
                />
              </div>

              <div className="workspace-field">
                <label htmlFor="longitude">Longitude</label>

                <input
                  id="longitude"
                  name="longitude"
                  type="number"
                  step="any"
                  min="-180"
                  max="180"
                  value={formData.longitude}
                  onChange={handleInputChange}
                  placeholder="e.g. 123.8854"
                  required
                />
              </div>
            </div>

            <div className="workspace-field">
              <label htmlFor="addressText">Address or Landmark</label>

              <input
                id="addressText"
                name="addressText"
                value={formData.addressText}
                onChange={handleInputChange}
                maxLength={255}
                placeholder="Enter the affected location"
                required
              />
            </div>

            {addressLookupMessage && (
            <p className="map-loading">{addressLookupMessage}</p>
            )}

            <button
              type="submit"
              className="primary-button"
              disabled={submitting}
            >
              {submitting ? "Submitting..." : "Submit Report"}
            </button>
          </form>
        </section>

        <section className="workspace-card">
          <div className="section-heading">
            <h3>My Submitted Reports</h3>
            <span>{reports.length} reports</span>
          </div>

          {reports.length === 0 ? (
            <p className="empty-state">
              You have not submitted any reports yet.
            </p>
          ) : (
            <div className="report-list">
              {reports.map((report) => (
                <article className="report-item" key={report.id}>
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

                  <p>
                    <strong>Location:</strong> {report.addressText}
                  </p>

                  <button
  type="button"
  className="secondary-button"
  onClick={() => handleToggleSupportingInformation(report)}
>
  {supportingInfoReportId === report.id
    ? "Hide Supporting Information"
    : "Add / View Supporting Information"}
</button>

{supportingInfoReportId === report.id && (
  <div className="supporting-information-panel">
    <h4>Additional Supporting Information</h4>

    {supportingInfoLoadingId === report.id ? (
      <p>Loading supporting information...</p>
    ) : (
      <>
        {supportingInfoFeedback[report.id]?.error && (
          <p className="error-message">
            {supportingInfoFeedback[report.id].error}
          </p>
        )}

        {supportingInfoFeedback[report.id]?.success && (
          <p className="success-message">
            {supportingInfoFeedback[report.id].success}
          </p>
        )}

        <form
          onSubmit={(event) =>
            handleSaveSupportingInformation(event, report)
          }
        >
          <div className="workspace-field">
            <label htmlFor={`supporting-info-${report.id}`}>
              Additional Details
            </label>

            <textarea
              id={`supporting-info-${report.id}`}
              value={supportingInfoValues[report.id] || ""}
              onChange={(event) =>
                handleSupportingInfoChange(
                  report.id,
                  event.target.value
                )
              }
              maxLength={2000}
              rows={4}
              readOnly={
                !["SUBMITTED", "UNDER_REVIEW"].includes(report.status)
              }
              placeholder="Add any additional details that may help the barangay review your report..."
            />

            <small>
              {(supportingInfoValues[report.id] || "").length}/2000 characters
            </small>
          </div>

          {["SUBMITTED", "UNDER_REVIEW"].includes(report.status) ? (
            <button
              type="submit"
              className="primary-button"
              disabled={supportingInfoSavingId === report.id}
            >
              {supportingInfoSavingId === report.id
                ? "Saving..."
                : "Save Supporting Information"}
            </button>
          ) : (
            <p className="supporting-info-locked">
              This report has already been assigned or closed. Supporting
              information can no longer be edited.
            </p>
          )}
        </form>
      </>
    )}
  </div>
)}

                  <button
                    type="button"
                    className="secondary-button"
                    onClick={() => handleToggleHistory(report.id)}
                  >
                    {expandedReport === report.id
                      ? "Hide Progress History"
                      : "View Progress History"}
                  </button>

                  {expandedReport === report.id && (
                    <div className="history-panel">
                      <h4>Status History</h4>

                      {historyLoading && (
                        <p>Loading status history...</p>
                      )}

                      {history[report.id]?.length > 0 ? (
                        history[report.id].map((entry, index) => (
                          <div className="history-entry" key={index}>
                            <strong>
                              {entry.previousStatus
                                ? `${formatStatus(entry.previousStatus)} → `
                                : ""}
                              {formatStatus(entry.newStatus)}
                            </strong>

                            <p>
                              Changed by: {entry.changedBy}
                            </p>

                            <p>
                              {entry.remarks || "No remarks provided."}
                            </p>

                            <small>{formatDate(entry.changedAt)}</small>
                          </div>
                        ))
                      ) : (
                        !historyLoading && (
                          <p>No status history available.</p>
                        )
                      )}
                    </div>
                  )}
                </article>
              ))}
            </div>
          )}
        </section>
      </div>

      
    </section>
  );
}

export default ResidentWorkspace;