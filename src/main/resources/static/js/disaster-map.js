(() => {
    const container = document.getElementById('alert-map');
    const mapStatus = document.getElementById('map-status');
    const status = document.getElementById('location-status');
    const banner = document.getElementById('nearby-banner');
    const check = document.getElementById('recheck-btn');
    const severityColor = { LOW: '#0d6efd', MEDIUM: '#b16800', HIGH: '#dd5d00', CRITICAL: '#b92235' };
    let map;
    let userMarker;

    function popup(title, text) {
        const content = document.createElement('div');
        const heading = document.createElement('strong');
        heading.textContent = title;
        const description = document.createElement('p');
        description.textContent = text;
        content.append(heading, description);
        return content;
    }

    if (window.L) {
        map = L.map(container).setView([23.8103, 90.4125], 7);
        L.tileLayer('https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png', {
            attribution: '&copy; OpenStreetMap contributors'
        }).addTo(map);
        for (const alert of activeAlerts) {
            const color = severityColor[alert.severity];
            const center = [alert.centerLatitude, alert.centerLongitude];
            const settings = { color, fillOpacity: 0.22 };
            let zone;
            if (alert.zoneType === 'SQUARE') {
                const latitudeDelta = alert.radiusMeters / 111320;
                const scale = Math.max(0.000001, Math.cos(center[0] * Math.PI / 180));
                const longitudeDelta = Math.min(180, latitudeDelta / scale);
                zone = L.rectangle([
                    [Math.max(-90, center[0] - latitudeDelta), center[1] - longitudeDelta],
                    [Math.min(90, center[0] + latitudeDelta), center[1] + longitudeDelta]
                ], settings);
            } else {
                zone = L.circle(center, { ...settings, radius: alert.radiusMeters });
            }
            zone.bindPopup(popup(alert.title, alert.description)).addTo(map);
        }
        for (const area of incidentAreas) {
            L.circleMarker([area.latitude, area.longitude], { radius: 8, color: '#5b3885', fillOpacity: 0.75 })
                .bindPopup(popup('Reported incident area', 'Approximate location of an active emergency request.'))
                .addTo(map);
        }
        const privateLayer = document.querySelector('[data-incident-endpoint]');
        if (privateLayer) {
            fetch(privateLayer.dataset.url).then(response => {
                if (!response.ok) throw new Error('Incident data unavailable');
                return response.json();
            }).then(markers => {
                for (const marker of markers) {
                    L.marker([marker.latitude, marker.longitude], { title: 'Emergency request ' + marker.requestId })
                        .bindPopup(popup('Request #' + marker.requestId, marker.category + ' · ' + marker.status))
                        .addTo(map);
                }
            }).catch(() => {
                mapStatus.textContent = 'Exact incident markers could not be loaded.';
            });
        }
    } else {
        container.hidden = true;
        mapStatus.textContent = 'The map could not load. Alerts and announcements are still available on this page.';
    }

    function resetLocation() {
        banner.hidden = true;
        if (userMarker) {
            userMarker.remove();
            userMarker = undefined;
        }
    }

    async function fetchNearby(latitude, longitude) {
        const query = new URLSearchParams({ lat: latitude, lng: longitude });
        try {
            const response = await fetch(nearbyUrl + '?' + query);
            if (!response.ok) throw new Error('Nearby alerts unavailable');
            const result = await response.json();
            status.textContent = result.alerts.length ? 'Location checked.' : 'No nearby warnings at your location.';
            if (map) {
                userMarker = L.marker([latitude, longitude]).addTo(map).bindPopup('Your location');
                map.setView([latitude, longitude], 11);
            }
            const closest = result.alerts[0];
            if (closest) {
                const title = closest.proximityBand === 'INSIDE' ? 'Inside alert area' : 'Nearby alert';
                banner.className = 'notice ' + (closest.proximityBand === 'INSIDE' ? 'notice-error' : 'notice-warning');
                banner.replaceChildren(popup(title + ' · ' + closest.alert.title, closest.alert.description));
                banner.hidden = false;
            }
        } catch {
            status.textContent = 'Nearby alerts could not be checked. Showing all public alerts.';
        } finally {
            check.disabled = false;
        }
    }

    function unavailable() {
        status.textContent = 'Location unavailable. Showing all public alerts and safety information.';
        check.disabled = false;
    }

    function checkLocationOnce() {
        resetLocation();
        if (!navigator.geolocation) {
            unavailable();
            return;
        }
        status.textContent = 'Checking your location for nearby alerts…';
        check.disabled = true;
        navigator.geolocation.getCurrentPosition(
            ({ coords }) => fetchNearby(coords.latitude, coords.longitude),
            unavailable,
            { timeout: 5000 }
        );
    }

    check.addEventListener('click', checkLocationOnce);
    checkLocationOnce();
})();
