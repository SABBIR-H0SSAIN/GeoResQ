(() => {
    const feed = document.getElementById('chatFeed');
    const form = document.getElementById('chatForm');
    const input = document.getElementById('chatInput');
    const statusLabel = document.getElementById('missionStatusLabel');
    if (!feed || !form || !input) {
        return;
    }

    const missionId = feed.dataset.missionId;
    const csrfToken = feed.dataset.csrfToken;
    const csrfHeader = feed.dataset.csrfHeader;

    function appendMessage(msg) {
        const emptyHint = document.getElementById('emptyChatHint');
        if (emptyHint) {
            emptyHint.remove();
        }
        const wrapper = document.createElement('article');
        wrapper.className = 'panel-item';

        const header = document.createElement('div');
        const sender = document.createElement('strong');
        sender.textContent = msg.senderName || msg.senderEmail || 'Participant';

        const time = document.createElement('small');
        time.textContent = msg.sentAt ? ' ' + msg.sentAt : '';

        const body = document.createElement('p');
        body.textContent = msg.content || '';

        header.appendChild(sender);
        header.appendChild(time);
        wrapper.appendChild(header);
        wrapper.appendChild(body);
        feed.appendChild(wrapper);
        feed.scrollTop = feed.scrollHeight;
    }

    let stompClient = null;
    if (window.StompJs && window.StompJs.Client) {
        const protocol = window.location.protocol === 'https:' ? 'wss:' : 'ws:';
        stompClient = new window.StompJs.Client({
            brokerURL: `${protocol}//${window.location.host}/ws`,
            reconnectDelay: 5000,
            onConnect: () => {
                stompClient.subscribe(`/topic/missions/${missionId}/chat`, (frame) => {
                    appendMessage(JSON.parse(frame.body));
                });
                stompClient.subscribe(`/topic/missions/${missionId}/status`, (frame) => {
                    const update = JSON.parse(frame.body);
                    if (statusLabel && update.newStatus) {
                        statusLabel.textContent = `Status updated: ${update.newStatus}`;
                    }
                });
            }
        });
        stompClient.activate();
    }

    form.addEventListener('submit', async (event) => {
        event.preventDefault();
        const content = input.value.trim();
        if (!content) {
            return;
        }
        if (stompClient && stompClient.connected) {
            stompClient.publish({
                destination: `/app/missions/${missionId}/chat`,
                body: JSON.stringify({ content })
            });
            input.value = '';
            return;
        }

        const headers = { 'Content-Type': 'application/json' };
        if (csrfToken && csrfHeader) {
            headers[csrfHeader] = csrfToken;
        }
        const response = await fetch(`/api/v1/missions/${missionId}/messages`, {
            method: 'POST',
            headers,
            body: JSON.stringify({ content })
        });
        if (response.ok) {
            appendMessage(await response.json());
            input.value = '';
        }
    });
})();
