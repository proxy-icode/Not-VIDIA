
let notifications = [];
let currentRoom = "2.04";
let toastTimer;

const panel = document.getElementById("notification-panel");
const bell = document.getElementById("bell");
const badge = document.getElementById("badge");
const list = document.getElementById("notification-list");
const toast = document.getElementById("toast");

// Open or close notification centre
function setPanel(open) {
    panel.hidden = !open;
    bell.setAttribute("aria-expanded", String(open));
}

bell.addEventListener("click", () => {
    setPanel(panel.hidden);
});

document.getElementById("close-panel")
    .addEventListener("click", () => {
        setPanel(false);
        bell.focus();
    });

// Add a notification and prevent duplicate IDs
function addNotification(id, title, message) {

    if (notifications.some(n => n.id === id)) {
        return;
    }

    const notification = {
        id: id,
        title: title,
        message: message,
        createdAt: new Date(),
        isRead: false
    };

    notifications.unshift(notification);

    renderNotifications();
    showToast(notification);
}

// Display notifications
function renderNotifications() {

    const unread = notifications.filter(n => !n.isRead).length;

    badge.textContent = unread;
    badge.hidden = unread === 0;

    document.getElementById("unread-count")
        .textContent = `${unread} unread`;

    list.replaceChildren();

    if (notifications.length === 0) {
        const empty = document.createElement("p");
        empty.className = "empty";
        empty.textContent = "You're all caught up!";
        list.appendChild(empty);
        return;
    }

    notifications.forEach(notification => {

        const card = document.createElement("button");
        card.className = "notification";

        if (!notification.isRead) {
            card.classList.add("unread");
        }

        const title = document.createElement("h3");
        title.textContent = notification.title;

        const message = document.createElement("p");
        message.textContent = notification.message;

        const time = document.createElement("time");
        time.textContent =
            notification.createdAt.toLocaleTimeString(
                [], { hour: "2-digit", minute: "2-digit" }
            );

        card.setAttribute(
            "aria-label",
            notification.title +
            (notification.isRead ? ", read" : ", unread") +
            ". " + notification.message
        );

        card.append(title, message, time);

        card.addEventListener("click", () => {
            notification.isRead = true;
            renderNotifications();
        });

        list.appendChild(card);
    });
}

// Mark all notifications as read
document.getElementById("mark-all")
    .addEventListener("click", () => {

        notifications.forEach(n => {
            n.isRead = true;
        });

        renderNotifications();
    });

// Temporary pop-up banner
function showToast(notification) {

    toast.replaceChildren();

    const title = document.createElement("strong");
    title.textContent = notification.title;

    const message = document.createElement("p");
    message.textContent = notification.message;

    toast.append(title, message);
    toast.hidden = false;

    clearTimeout(toastTimer);

    toastTimer = setTimeout(() => {
        toast.hidden = true;
    }, 5000);
}

// Simulate lecture reminder
document.getElementById("demo-lecture")
    .addEventListener("click", () => {

        addNotification(
            "lecture-1",
            "Upcoming lecture",
            "Software Engineering starts in 10 minutes. " +
            "Remember to check in at Room " + currentRoom + "."
        );
    });

// Simulate administrator changing lecture room
document.getElementById("demo-room")
    .addEventListener("click", () => {

        const newRoom = prompt("Enter new lecture room:");

        if (!newRoom || !newRoom.trim() ||
            newRoom.trim() === currentRoom) {
            return;
        }

        const oldRoom = currentRoom;
        currentRoom = newRoom.trim();

        document.getElementById("room")
            .textContent = "Room " + currentRoom;

        addNotification(
            "room-" + Date.now(),
            "Lecture room changed",
            `Software Engineering has moved from Room
             ${oldRoom} to Room ${currentRoom}.`
        );
    });

// Simulate assignment reminder
document.getElementById("demo-assignment")
    .addEventListener("click", () => {

        addNotification(
            "assignment-1",
            "Upcoming assignment deadline",
            "Portfolio 3 is due within 24 hours. " +
            "Check Gradescope for submission details."
        );
    });

// Reset demonstration
document.getElementById("demo-reset")
    .addEventListener("click", () => {

        notifications = [];
        currentRoom = "2.04";

        document.getElementById("room")
            .textContent = "Room 2.04";

        clearTimeout(toastTimer);
        toast.hidden = true;

        renderNotifications();
    });

renderNotifications();
