const messageList = document.getElementById("message-list");
const messageInput = document.getElementById("message-input");
const sendBtn = document.getElementById("send-btn");
const typingIndicator = document.getElementById("typing-indicator");
const newConversationBtn = document.getElementById("new-conversation-btn");

// One conversationId per browser tab session -- this is what lets the
// backend's ChatMemory (see ChatClientConfig.java) tell this customer's
// conversation apart from anyone else's. sessionStorage means a page
// refresh keeps the same conversation; a new tab/window gets a fresh one.
function getOrCreateConversationId() {
    let id = sessionStorage.getItem("conversationId");
    if (!id) {
        id = crypto.randomUUID();
        sessionStorage.setItem("conversationId", id);
    }
    return id;
}

let conversationId = getOrCreateConversationId();

function appendMessage(text, sender) {
    const row = document.createElement("div");
    row.className = `message ${sender}`;
    const bubble = document.createElement("div");
    bubble.className = "bubble";
    bubble.textContent = text;
    row.appendChild(bubble);
    messageList.appendChild(row);
    messageList.scrollTop = messageList.scrollHeight;
}

async function sendMessage() {
    const text = messageInput.value.trim();
    if (!text) return;

    appendMessage(text, "user");
    messageInput.value = "";
    sendBtn.disabled = true;
    typingIndicator.hidden = false;

    try {
        const response = await fetch("/chat/ask", {
            method: "POST",
            headers: { "Content-Type": "application/json" },
            body: JSON.stringify({ conversationId, message: text }),
        });

        if (!response.ok) {
            throw new Error(`Server responded with ${response.status}`);
        }

        const data = await response.json();
        appendMessage(data.answer, "bot");
    } catch (err) {
        appendMessage("Sorry, something went wrong reaching the assistant. Please try again.", "error");
        console.error(err);
    } finally {
        typingIndicator.hidden = true;
        sendBtn.disabled = false;
        messageInput.focus();
    }
}

sendBtn.addEventListener("click", sendMessage);
messageInput.addEventListener("keydown", (e) => {
    if (e.key === "Enter") sendMessage();
});

newConversationBtn.addEventListener("click", async () => {
    await fetch("/chat/reset", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ conversationId }),
    });
    conversationId = crypto.randomUUID();
    sessionStorage.setItem("conversationId", conversationId);
    messageList.innerHTML = "";
    appendMessage("Started a new conversation. How can I help?", "bot");
});
