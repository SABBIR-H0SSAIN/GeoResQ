(() => {
    const feed = document.getElementById('chatFeed');
    const form = document.getElementById('chatForm');
    const input = document.getElementById('chatInput');
    const connection = document.getElementById('chatConnection');
    const error = document.getElementById('chatError');
    const statusLabel = document.querySelector('#missionStatusLabel .status');
    if (!feed || !form || !input) {
        return;
    }

    const missionId = feed.dataset.missionId;
    const csrfToken = feed.dataset.csrfToken;
    const csrfHeader = feed.dataset.csrfHeader;

    const messagesUrl = `/api/v1/missions/${missionId}/messages`;
    const seen = new Set([...feed.querySelectorAll('[data-message-id]')].map(node => node.dataset.messageId));
    const messageTime = new Intl.DateTimeFormat(undefined, { dateStyle: 'medium', timeStyle: 'short' });

    function formatTime(time) {
        const date = new Date(time.dateTime);
        if (!Number.isNaN(date.valueOf())) {
            time.textContent = messageTime.format(date);
        }
    }

    feed.querySelectorAll('time').forEach(formatTime);

    function appendMessage(msg) {
        const id = String(msg.id);
        if (seen.has(id)) return;
        seen.add(id);
        const emptyHint = document.getElementById('emptyChatHint');
        if (emptyHint) {
            emptyHint.remove();
        }
        const wrapper = document.createElement('article');
        wrapper.className = 'panel-item';

        const header = document.createElement('div');
        const sender = document.createElement('strong');
        sender.textContent = msg.senderName || msg.senderEmail || 'Participant';

        const time = document.createElement('time');
        if (msg.sentAt) {
            time.dateTime = msg.sentAt;
            formatTime(time);
        }

        const body = document.createElement('p');
        body.textContent = msg.content || '';

        header.appendChild(sender);
        header.appendChild(time);
        wrapper.appendChild(header);
        wrapper.appendChild(body);
        feed.appendChild(wrapper);
        feed.scrollTop = feed.scrollHeight;
    }

    async function refreshMessages() {
        try {
            const response = await fetch(messagesUrl, { cache: 'no-store' });
            if (response.ok) (await response.json()).forEach(appendMessage);
        } catch {
            connection.textContent = 'Unable to refresh messages. Check your connection.';
        }
    }

    let stompClient = null;
    function fallback() {
        connection.textContent = 'Live connection unavailable. Messages refresh every few seconds.';
    }
    window.setInterval(() => {
        if (!stompClient?.connected && !document.hidden) refreshMessages();
    }, 4000);
    if (window.StompJs && window.StompJs.Client) {
        const protocol = window.location.protocol === 'https:' ? 'wss:' : 'ws:';
        stompClient = new window.StompJs.Client({
            brokerURL: `${protocol}//${window.location.host}/ws`,
            reconnectDelay: 5000,
            onWebSocketClose: fallback,
            onWebSocketError: fallback,
            onStompError: (frame) => {
                error.textContent = frame.headers.message || 'Live chat could not complete the action.';
                error.hidden = false;
                fallback();
            },
            onConnect: () => {
                connection.textContent = 'Live chat connected';
                stompClient.subscribe(`/topic/missions/${missionId}/chat`, (frame) => {
                    appendMessage(JSON.parse(frame.body));
                });
                stompClient.subscribe(`/topic/missions/${missionId}/status`, (frame) => {
                    const update = JSON.parse(frame.body);
                    if (statusLabel && update.newStatus) {
                        const status = update.newStatus;
                        statusLabel.dataset.status = status;
                        statusLabel.textContent = status[0] + status.slice(1).toLowerCase().replaceAll('_', ' ');
                    }
                });
                refreshMessages();
            }
        });
        stompClient.activate();
    } else {
        fallback();
    }

    form.addEventListener('submit', async (event) => {
        event.preventDefault();
        error.hidden = true;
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
        const submit = form.querySelector('button[type="submit"]');
        submit.disabled = true;
        try {
            const response = await fetch(messagesUrl, {
                method: 'POST',
                headers,
                body: JSON.stringify({ content })
            });
            if (!response.ok) throw new Error('Send failed');
            appendMessage(await response.json());
            if (input.value.trim() === content) input.value = '';
        } catch {
            error.textContent = 'Message could not be sent. Try again.';
            error.hidden = false;
        } finally {
            submit.disabled = false;
        }
    });
})();
