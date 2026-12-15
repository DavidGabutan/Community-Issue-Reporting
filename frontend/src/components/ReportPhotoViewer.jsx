import { useEffect, useState } from "react";
import api from "../services/api";

export default function ReportPhotoViewer({ reportId }) {
  const [photoUrl, setPhotoUrl] = useState("");
  const [loading, setLoading] = useState(true);
  const [message, setMessage] = useState("");

  useEffect(() => {
    let objectUrl = null;
    let cancelled = false;

    async function loadPhoto() {
      setLoading(true);
      setMessage("");
      setPhotoUrl("");

      try {
        const response = await api.get(
          `/reports/${reportId}/photo`,
          { responseType: "blob" }
        );

        if (cancelled) return;

        objectUrl = URL.createObjectURL(response.data);
        setPhotoUrl(objectUrl);
      } catch (err) {
        if (cancelled) return;

        if (err.response?.status === 400) {
          setMessage("No supporting photo is attached to this report.");
        } else if (err.response?.status === 403) {
          setMessage("You are not authorized to view this photo.");
        } else {
          setMessage("Unable to load the supporting photo.");
        }
      } finally {
        if (!cancelled) {
          setLoading(false);
        }
      }
    }

    loadPhoto();

    return () => {
      cancelled = true;

      if (objectUrl) {
        URL.revokeObjectURL(objectUrl);
      }
    };
  }, [reportId]);

  return (
    <div className="report-photo-viewer">
      <h4>Supporting Photo</h4>

      {loading && (
        <p className="empty-state">Loading photo...</p>
      )}

      {message && (
        <p className="empty-state">{message}</p>
      )}

      {photoUrl && (
        <a
          href={photoUrl}
          target="_blank"
          rel="noopener noreferrer"
          className="report-photo-link"
        >
          <img
            src={photoUrl}
            alt="Supporting community issue"
            className="report-detail-photo"
          />
          <span>Click to view full image</span>
        </a>
      )}
    </div>
  );
}