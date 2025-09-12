const API_BASE_URL = 'http://localhost:8080';
let currentFilter = 'all';
let userId = null;
let allNotifications = [];
let filteredNotifications = [];

const notificationsContainer = document.getElementById('notifications-container');
const emptyState = document.getElementById('empty-state');
const totalCount = document.getElementById('total-count');
const unreadCount = document.getElementById('unread-count');
const adminCount = document.getElementById('admin-count');
const managerCount = document.getElementById('manager-count');
const showingCount = document.getElementById('showing-count');

document.addEventListener('DOMContentLoaded', function() {
    checkAuthentication();
    setupEventListeners();
});

function checkAuthentication() {
    try {
        let loggedInUser = localStorage.getItem('loggedInUser');
        if (!loggedInUser) {
            redirectToLogin('Please log in to access notifications');
            return;
        }
        const user = JSON.parse(loggedInUser);
        if (!user.id) {
            throw new Error('Invalid user data: missing ID');
        }
        userId = user.id;
        initializeNotifications();
    } catch (e) {
        console.error('Error checking authentication:', e);
        redirectToLogin('Your session has expired. Please log in again.');
    }
}

function redirectToLogin(message) {
    if (message) {
        sessionStorage.setItem('loginMessage', message);
    }
    localStorage.removeItem('loggedInUser');
    window.location.href = 'login.html';
}

function initializeNotifications() {
    fetchNotifications();
    fetchNotificationCounts();
}

function setupEventListeners() {
    document.querySelectorAll('.filter-btn').forEach(btn => {
        btn.addEventListener('click', (e) => {
            document.querySelectorAll('.filter-btn').forEach(b => b.classList.remove('active'));
            e.target.classList.add('active');
            currentFilter = e.target.dataset.filter;
            applyCurrentFilter();
        });
    });

    document.getElementById('mark-all-read').addEventListener('click', markAllAsRead);
    document.getElementById('clear-all').addEventListener('click', () => {
        if (confirm('Are you sure you want to clear all notifications?')) {
            clearAllNotifications();
        }
    });
}

function fetchNotifications() {
    if (!userId) {
        console.error('User ID is null');
        showErrorState('User ID is null');
        return;
    }
    showLoadingState();
    fetch(`${API_BASE_URL}/api/notifications?userId=${userId}`)
        .then(response => {
            if (!response.ok) throw new Error(`HTTP error! status: ${response.status}`);
            return response.json();
        })
        .then(data => {
            allNotifications = data;
            applyCurrentFilter();
        })
        .catch(error => {
            console.error('Error fetching notifications:', error);
            showErrorState(error.message);
        })
        .finally(() => hideLoadingState());
}

function applyCurrentFilter() {
    if (currentFilter === 'all') {
        filteredNotifications = [...allNotifications];
    } else if (currentFilter === 'unread') {
        filteredNotifications = allNotifications.filter(n => !n.isRead);
    } else {
        filteredNotifications = allNotifications.filter(n => n.sentRole === currentFilter);
    }
    renderNotifications(filteredNotifications);
    showingCount.textContent = filteredNotifications.length;
}

function fetchNotificationCounts() {
    if (!userId) {
        console.error('User ID is null');
        return;
    }
    fetch(`${API_BASE_URL}/api/notifications/counts?userId=${userId}`)
        .then(response => {
            if (!response.ok) throw new Error(`HTTP error! status: ${response.status}`);
            return response.json();
        })
        .then(data => {
            totalCount.textContent = data.total || 0;
            unreadCount.textContent = data.unread || 0;
            adminCount.textContent = data.admin || 0;
            managerCount.textContent = data.manager || 0;
        })
        .catch(error => console.error('Error fetching counts:', error));
}

function renderNotifications(notifications) {
    if (notifications.length === 0) {
        notificationsContainer.innerHTML = '';
        emptyState.classList.remove('hidden');
        return;
    }
    emptyState.classList.add('hidden');
    notificationsContainer.innerHTML = '';
    notifications.forEach(notification => {
        const notificationElement = createNotificationElement(notification);
        notificationsContainer.appendChild(notificationElement);
    });
    lucide.createIcons();
}

function createNotificationElement(notification) {
    const div = document.createElement('div');
    div.className = `notification-card p-6 ${notification.sentRole} ${!notification.isRead ? 'unread' : ''}`;
    const timeAgo = getTimeAgo(notification.sentAt);
    const priorityColor = notification.priority === 'urgent' ? 'text-red-600' :
                         notification.priority === 'high' ? 'text-orange-600' : 'text-gray-600';
    div.innerHTML = `
        <div class="flex items-start justify-between">
            <div class="flex-1 cursor-pointer" onclick="handleNotificationClick(${notification.id})">
                <div class="flex items-center space-x-3 mb-2">
                    <div class="flex items-center space-x-2">
                        ${getTypeIcon(notification.sentRole)}
                        <span class="text-sm font-medium text-gray-600">${notification.sentBy}</span>
                    </div>
                    ${!notification.isRead ? '<div class="w-2 h-2 bg-blue-500 rounded-full"></div>' : ''}
                </div>
                <h3 class="text-lg font-semibold text-gray-900 mb-2">${notification.subject}</h3>
                <p class="text-gray-700 mb-3">${notification.message}</p>
                <div class="flex items-center space-x-4 text-sm text-gray-500">
                    <span class="flex items-center">
                        <i data-lucide="clock" class="h-4 w-4 mr-1"></i>
                        ${timeAgo}
                    </span>
                    <span class="flex items-center ${priorityColor}">
                        <i data-lucide="flag" class="h-4 w-4 mr-1"></i>
                        ${notification.priority.charAt(0).toUpperCase() + notification.priority.slice(1)}
                    </span>
                </div>
            </div>
            <div class="flex items-center space-x-2 ml-4">
                ${!notification.isRead ?
                    `<button class="text-blue-600 hover:text-blue-800 text-sm font-medium" onclick="event.stopPropagation(); markAsRead(${notification.id})">
                        Mark as Read
                    </button>` :
                    '<span class="text-green-600 text-sm font-medium">Read</span>'
                }
                <button class="text-red-600 hover:text-red-800 text-sm font-medium ml-2" onclick="event.stopPropagation(); deleteNotification(${notification.id})">
                    Delete
                </button>
            </div>
        </div>
    `;
    return div;
}

function showLoadingState() {
    notificationsContainer.innerHTML = `
        <div class="flex justify-center items-center py-12">
            <div class="animate-spin rounded-full h-12 w-12 border-t-2 border-b-2 border-blue-500"></div>
        </div>
    `;
    emptyState.classList.add('hidden');
}

function showErrorState(errorMessage) {
    notificationsContainer.innerHTML = `
        <div class="text-center py-12">
            <i data-lucide="alert-circle" class="h-16 w-16 text-red-500 mx-auto mb-4"></i>
            <h3 class="text-lg font-medium text-gray-900 mb-2">Error Loading Notifications</h3>
            <p class="text-gray-500 mb-4">Unable to load notifications. Please try again later.</p>
            <p class="text-red-500 text-sm mb-4">Error details: ${errorMessage}</p>
            <button onclick="fetchNotifications()" class="mt-4 px-4 py-2 bg-blue-600 text-white rounded-md hover:bg-blue-700 transition-colors">
                Retry
            </button>
        </div>
    `;
    emptyState.classList.add('hidden');
    lucide.createIcons();
}

function hideLoadingState() {}

function getTypeIcon(type) {
    const icons = {
        'admin': '<i data-lucide="shield" class="h-5 w-5 text-blue-600"></i>',
        'manager': '<i data-lucide="users" class="h-5 w-5 text-green-600"></i>',
        'super-admin': '<i data-lucide="crown" class="h-5 w-5 text-yellow-600"></i>'
    };
    return icons[type] || '< i data-lucide="bell" class="h-5 w-5 text-gray-600"></i>';
}

function getTimeAgo(timestamp) {
    const now = new Date();
    const timestampDate = new Date(timestamp);
    const diff = now - timestampDate;
    const minutes = Math.floor(diff / 60000);
    const hours = Math.floor(diff / 3600000);
    const days = Math.floor(diff / 86400000);
    if (days > 0) return `${days} day${days > 1 ? 's' : ''} ago`;
    if (hours > 0) return `${hours} hour${hours > 1 ? 's' : ''} ago`;
    if (minutes > 0) return `${minutes} minute${minutes > 1 ? 's' : ''} ago`;
    return 'Just now';
}

function handleNotificationClick(notificationId) {
    const notification = allNotifications.find(n => n.id === notificationId);
    if (!notification) return;
    if (!notification.isRead) {
        markAsRead(notificationId);
    }
    showNotificationModal(notification);
}

function showNotificationModal(notification) {
    const modal = document.getElementById('notificationModal');
    const timeAgo = getTimeAgo(notification.sentAt);
    const priorityColor = notification.priority === 'urgent' ? 'text-red-600' :
                         notification.priority === 'high' ? 'text-orange-600' : 'text-gray-600';
    modal.innerHTML = `
        <div class="bg-white rounded-lg shadow-xl max-w-md w-full mx-4">
            <div class="p-6">
                <div class="flex justify-between items-start mb-4">
                    <div class="flex items-center space-x-2">
                        ${getTypeIcon(notification.sentRole)}
                        <h3 class="text-lg font-semibold text-gray-900">${notification.subject}</h3>
                    </div>
                    <button onclick="closeNotificationModal()" class="text-gray-400 hover:text-gray-500">
                        <i data-lucide="x" class="h-6 w-6"></i>
                    </button>
                </div>
                <div class="mb-4">
                    <p class="text-sm text-gray-600 mb-2">From: ${notification.sentBy}</p>
                    <p class="text-gray-700">${notification.message}</p>
                </div>
                <div class="flex justify-between items-center text-sm text-gray-500">
                    <span class="flex items-center">
                        <i data-lucide="clock" class="h-4 w-4 mr-1"></i>
                        ${timeAgo}
                    </span>
                    <span class="flex items-center ${priorityColor}">
                        <i data-lucide="flag" class="h-4 w-4 mr-1"></i>
                        ${notification.priority.charAt(0).toUpperCase() + notification.priority.slice(1)}
                    </span>
                </div>
                <div class="mt-6 flex justify-end">
                    <button onclick="closeNotificationModal()" class="px-4 py-2 bg-blue-600 text-white rounded-md hover:bg-blue-700 transition-colors">
                        Close
                    </button>
                </div>
            </div>
        </div>
    `;
    modal.classList.remove('hidden');
    lucide.createIcons();
}

function closeNotificationModal() {
    document.getElementById('notificationModal').classList.add('hidden');
}

function markAsRead(id) {
    fetch(`${API_BASE_URL}/api/notifications/${id}/read?userId=${userId}`, {
        method: 'PUT'
    })
    .then(response => {
        if (response.ok) {
            allNotifications.find(n => n.id === id).isRead = true;
            applyCurrentFilter();
            fetchNotificationCounts();
        }
    })
    .catch(error => console.error('Error marking as read:', error));
}

function deleteNotification(id) {
    if (confirm('Are you sure you want to delete this notification?')) {
        fetch(`${API_BASE_URL}/api/notifications/${id}?userId=${userId}`, {
            method: 'DELETE'
        })
        .then(response => {
            if (response.ok) {
                allNotifications = allNotifications.filter(n => n.id !== id);
                applyCurrentFilter();
                fetchNotificationCounts();
            }
        })
        .catch(error => console.error('Error deleting notification:', error));
    }
}

function markAllAsRead() {
    fetch(`${API_BASE_URL}/api/notifications/read-all?userId=${userId}`, {
        method: 'PUT'
    })
    .then(response => {
        if (response.ok) {
            allNotifications.forEach(n => n.isRead = true);
            applyCurrentFilter();
            fetchNotificationCounts();
        }
    })
    .catch(error => console.error('Error marking all as read:', error));
}

function clearAllNotifications() {
    fetch(`${API_BASE_URL}/api/notifications?userId=${userId}`, {
        method: 'DELETE'
    })
    .then(response => {
        if (response.ok) {
            allNotifications = [];
            applyCurrentFilter();
            fetchNotificationCounts();
        }
    })
    .catch(error => console.error('Error clearing notifications:', error));
}