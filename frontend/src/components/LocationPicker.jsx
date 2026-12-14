import { useEffect, useRef, useState } from "react";
import { setOptions, importLibrary } from "@googlemaps/js-api-loader";

const DEFAULT_CENTER = {
  lat: 10.3157,
  lng: 123.8854,
};

let configuredKey = null;

function LocationPicker({
  latitude,
  longitude,
  onLocationSelect,
}) {
  const mapElementRef = useRef(null);
  const mapInstanceRef = useRef(null);
  const markerRef = useRef(null);
  const markerLibraryRef = useRef(null);
  const callbackRef = useRef(onLocationSelect);

  const [mapError, setMapError] = useState("");
  const [mapReady, setMapReady] = useState(false);

  useEffect(() => {
    callbackRef.current = onLocationSelect;
  }, [onLocationSelect]);

  useEffect(() => {
    let cancelled = false;
    let clickListener = null;

    const initializeMap = async () => {
      try {
        const apiKey = import.meta.env.VITE_GOOGLE_MAPS_API_KEY;

        if (!apiKey) {
          throw new Error(
            "Google Maps API key is missing. Check your frontend .env.local file."
          );
        }

        if (!configuredKey) {
          setOptions({
            key: apiKey,
            v: "weekly",
          });

          configuredKey = apiKey;
        } else if (configuredKey !== apiKey) {
          throw new Error(
            "Google Maps was already initialized with a different API key."
          );
        }

        const { Map } = await importLibrary("maps");
        const { AdvancedMarkerElement } =
          await importLibrary("marker");

        if (cancelled || !mapElementRef.current) {
          return;
        }

        markerLibraryRef.current = AdvancedMarkerElement;

        const hasCoordinates =
          latitude !== "" &&
          longitude !== "" &&
          Number.isFinite(Number(latitude)) &&
          Number.isFinite(Number(longitude)) &&
          Number(latitude) >= -90 &&
          Number(latitude) <= 90 &&
          Number(longitude) >= -180 &&
          Number(longitude) <= 180;

        const initialCenter = hasCoordinates
          ? {
              lat: Number(latitude),
              lng: Number(longitude),
            }
          : DEFAULT_CENTER;

        const map = new Map(mapElementRef.current, {
          center: initialCenter,
          zoom: 15,
          mapId: "DEMO_MAP_ID",
          streetViewControl: false,
          fullscreenControl: true,
          mapTypeControl: true,
        });

        mapInstanceRef.current = map;

        const placeMarker = (position) => {
          if (!position) return;

          if (markerRef.current) {
            markerRef.current.position = position;
          } else {
            const marker = new AdvancedMarkerElement({
              map,
              position,
              title: "Selected report location",
              gmpDraggable: true,
            });

            marker.addListener("dragend", () => {
              const markerPosition = marker.position;

              const lat =
                typeof markerPosition.lat === "function"
                  ? markerPosition.lat()
                  : markerPosition.lat;

              const lng =
                typeof markerPosition.lng === "function"
                  ? markerPosition.lng()
                  : markerPosition.lng;

              callbackRef.current?.({
                latitude: Number(lat.toFixed(7)),
                longitude: Number(lng.toFixed(7)),
              });
            });

            markerRef.current = marker;
          }

          map.panTo(position);

          callbackRef.current?.({
            latitude: Number(position.lat.toFixed(7)),
            longitude: Number(position.lng.toFixed(7)),
          });
        };

        if (hasCoordinates) {
          const startingPosition = {
            lat: Number(latitude),
            lng: Number(longitude),
          };

          const marker = new AdvancedMarkerElement({
            map,
            position: startingPosition,
            title: "Selected report location",
            gmpDraggable: true,
          });

          marker.addListener("dragend", () => {
            const markerPosition = marker.position;

            const lat =
              typeof markerPosition.lat === "function"
                ? markerPosition.lat()
                : markerPosition.lat;

            const lng =
              typeof markerPosition.lng === "function"
                ? markerPosition.lng()
                : markerPosition.lng;

            callbackRef.current?.({
              latitude: Number(lat.toFixed(7)),
              longitude: Number(lng.toFixed(7)),
            });
          });

          markerRef.current = marker;
        }

        clickListener = map.addListener("click", (event) => {
          if (!event.latLng) return;

          placeMarker(event.latLng.toJSON());
        });

        // Keep marker placement available to the map-click listener.
        mapInstanceRef.current.placeMarker = placeMarker;

        setMapReady(true);
      } catch (error) {
        console.error("Google Maps initialization failed:", error);

        if (!cancelled) {
          setMapError(
            error.message || "Unable to load Google Maps."
          );
        }
      }
    };

    initializeMap();

    return () => {
      cancelled = true;

      if (clickListener) {
        clickListener.remove();
      }

      if (markerRef.current) {
        markerRef.current.map = null;
        markerRef.current = null;
      }

      mapInstanceRef.current = null;
      setMapReady(false);
    };
  }, []);

  // Keep the map marker synchronized with browser geolocation
  // and manually edited coordinate fields.
  useEffect(() => {
    const map = mapInstanceRef.current;

    if (!map || !mapReady) return;

    if (
      latitude === "" ||
      longitude === "" ||
      !Number.isFinite(Number(latitude)) ||
      !Number.isFinite(Number(longitude))
    ) {
      return;
    }

    const lat = Number(latitude);
    const lng = Number(longitude);

    if (lat < -90 || lat > 90 || lng < -180 || lng > 180) {
      return;
    }

    const position = { lat, lng };

    if (markerRef.current) {
      markerRef.current.position = position;
    } else if (markerLibraryRef.current) {
      markerRef.current = new markerLibraryRef.current({
        map,
        position,
        title: "Selected report location",
        gmpDraggable: true,
      });

      markerRef.current.addListener("dragend", () => {
        const markerPosition = markerRef.current.position;

        const markerLat =
          typeof markerPosition.lat === "function"
            ? markerPosition.lat()
            : markerPosition.lat;

        const markerLng =
          typeof markerPosition.lng === "function"
            ? markerPosition.lng()
            : markerPosition.lng;

        callbackRef.current?.({
          latitude: Number(markerLat.toFixed(7)),
          longitude: Number(markerLng.toFixed(7)),
        });
      });
    }

    map.panTo(position);
  }, [latitude, longitude, mapReady]);

  return (
    <div className="location-picker">
      <div className="location-picker-heading">
        <h4>Select Report Location</h4>
        <p>Click anywhere on the map to place a marker. You can also drag the marker.</p>
      </div>

      {mapError ? (
        <div className="error-message">
          {mapError}
        </div>
      ) : (
        <>
          <div
            ref={mapElementRef}
            className="google-map-container"
            aria-label="Interactive report location map"
          />

          {!mapReady && (
            <p className="map-loading">Loading Google Maps...</p>
          )}
        </>
      )}
    </div>
  );
}

export default LocationPicker;