
// =====================================================
// COLLEGE MEETING TRACKER - MAIN JAVASCRIPT
// =====================================================

// ---------------- API FUNCTION ----------------

const api = async (url, options = {}) => {
    const config = {
        credentials: 'same-origin',
        headers: { 'Content-Type': 'application/json' },
        ...options
    };

    const response = await fetch('/api' + url, config);

    if (response.status === 401) {
        if (location.pathname !== '/' &&
            !location.pathname.endsWith('/index.html')) {
            location.href = '/';
        }
        throw new Error('Please sign in again.');
    }

    const data = await response.json().catch(() => ({}));

    if (!response.ok) {
        throw new Error(data.message || 'Request failed');
    }

    return data;
};

// ---------------- COMMON VARIABLES ----------------

const currentPath = location.pathname;

let meetingsCache = [];
let usersCache = [];
let actionCache = [];

const typeName = type => ({
    'PRINCIPAL_HOD_SECURITY': 'Principal + HOD + Security',
    'HOD_FACULTY': 'HOD + Faculty',
    'PRINCIPAL_HOD': 'Principal + HOD'
}[type] || type || '—');

function esc(value) {
    return String(value ?? '').replace(/[&<>"']/g, char => ({
        '&': '&amp;',
        '<': '&lt;',
        '>': '&gt;',
        '"': '&quot;',
        "'": '&#39;'
    }[char]));
}

function isOverdue(action) {
    return action.deadline &&
        action.deadline < new Date().toISOString().slice(0, 10) &&
        action.status !== 'COMPLETED';
}

// ---------------- PAGE INITIALIZATION ----------------

async function initPage() {
    if (currentPath === '/' || currentPath === '/index.html') {
        initLogin();
        return;
    }

    try {
        const me = await api('/auth/me');
        window.currentUser = me;

        document.querySelectorAll('#userName').forEach(
            element => element.textContent = me.name
        );

        document.querySelectorAll('#userRole').forEach(
            element => element.textContent = me.role
        );

        document.querySelectorAll('#avatar').forEach(
            element => element.textContent = me.name.charAt(0)
        );

    } catch (error) {
        console.error(error);
        return;
    }

    document.getElementById('logoutBtn')?.addEventListener(
        'click',
        async () => {
            try {
                await api('/auth/logout', { method: 'POST' });
                location.href = '/';
            } catch (error) {
                alert(error.message);
            }
        }
    );

    if (currentPath.includes('dashboard')) loadDashboard();
    if (currentPath.includes('meetings')) loadMeetings();
    if (currentPath.includes('actions')) loadActions();
    if (currentPath.includes('minutes')) loadMinutesWorkspace();
    if (currentPath.includes('reports')) loadReportOptions();
    if (currentPath.includes('users')) loadUsers();
}

document.addEventListener('DOMContentLoaded', initPage);

// ---------------- LOGIN ----------------

function initLogin() {
    const form = document.getElementById('loginForm');
    if (!form) return;

    form.addEventListener('submit', async event => {
        event.preventDefault();

        const error = document.getElementById('loginError');
        error.textContent = '';

        try {
            await api('/auth/login', {
                method: 'POST',
                body: JSON.stringify({
                    email: document.getElementById('email').value,
                    password: document.getElementById('password').value
                })
            });

            location.href = '/dashboard.html';

        } catch (err) {
            error.textContent = err.message;
        }
    });
}

// ---------------- DASHBOARD ----------------

async function loadDashboard() {
    try {
        const data = await api('/dashboard');

        document.getElementById('statMeetings').textContent = data.meetings;
        document.getElementById('statCompleted').textContent = data.completed;
        document.getElementById('statProgress').textContent = data.inProgress;
        document.getElementById('statOverdue').textContent = data.overdue;

        document.getElementById('actionTotal').innerHTML =
            data.actions + ' <small>total actions</small>';

        document.getElementById('completedBar').style.width =
            (data.actions ? data.completed / data.actions * 100 : 0) + '%';

    } catch (error) {
        console.error('Dashboard error:', error);
    }
}

// ---------------- MEETINGS ----------------

async function loadMeetings() {
    try {
        meetingsCache = await api('/meetings');
        renderMeetings(meetingsCache);

        const search = document.getElementById('meetingSearch');

        if (search && search.dataset.listenerAttached !== 'true') {
            search.dataset.listenerAttached = 'true';

            search.addEventListener('input', event => {
                const value = event.target.value.toLowerCase();

                renderMeetings(
                    meetingsCache.filter(meeting =>
                        (
                            meeting.meetingTitle +
                            meeting.department +
                            typeName(meeting.meetingType)
                        ).toLowerCase().includes(value)
                    )
                );
            });
        }

    } catch (error) {
        console.error(error);
    }

    const form = document.getElementById('meetingForm');

    if (form && form.dataset.listenerAttached !== 'true') {
        form.dataset.listenerAttached = 'true';

        form.addEventListener('submit', async event => {
            event.preventDefault();

            const data = Object.fromEntries(new FormData(form));

            try {
                await api('/meetings', {
                    method: 'POST',
                    body: JSON.stringify(data)
                });

                form.reset();
                document.getElementById('meetingModal')
                    ?.classList.remove('show');

                document.getElementById('meetingMessage').textContent = '';

                await loadMeetings();

            } catch (error) {
                document.getElementById('meetingMessage').textContent =
                    error.message;
            }
        });
    }
}

function renderMeetings(list) {
    const body = document.getElementById('meetingRows');
    if (!body) return;

    body.innerHTML = list.length
        ? list.map(meeting => `
            <tr>
                <td>
                    <b>${esc(meeting.meetingTitle)}</b>
                    <br>
                    <small>${esc(meeting.createdByName || '')}</small>
                </td>
                <td>${esc(typeName(meeting.meetingType))}</td>
                <td>${esc(meeting.department || '—')}</td>
                <td>${esc(meeting.meetingDate || '—')}</td>
                <td>${esc(meeting.venue || '—')}</td>
                <td>
                    <a class="table-link"
                       href="/minutes.html?meetingId=${meeting.meetingId}">
                       Minutes
                    </a>
                    ·
                    <a class="table-link"
                       href="/reports.html?meetingId=${meeting.meetingId}">
                       View ATR →
                    </a>
                </td>
            </tr>
        `).join('')
        : '<tr><td colspan="6">No meetings found. Create your first meeting.</td></tr>';
}

// ---------------- USERS ----------------

async function loadUsers() {
    try {
        usersCache = await api('/users');

        const body = document.getElementById('userRows');
        if (!body) return;

        body.innerHTML = usersCache
            .filter(user => user.role !== 'STUDENT')
            .map(user => `
                <tr>
                    <td><b>${esc(user.name)}</b></td>
                    <td>${esc(user.email)}</td>
                    <td>
                        <span class="tag blue-tag">
                            ${esc(user.role)}
                        </span>
                    </td>
                    <td>${esc(user.department || '—')}</td>
                </tr>
            `).join('');

    } catch (error) {
        console.error(error);
    }
}

// =====================================================
// ACTION TRACKING
// =====================================================

async function loadActions() {
    try {
        const [items, meetings, users] = await Promise.all([
            api('/actions'),
            api('/meetings'),
            api('/users')
        ]);

        actionCache = items;
        window.actionCache = items;

        meetingsCache = meetings;
        usersCache = users.filter(user => user.role !== 'STUDENT');

        // Populate meeting dropdown
        const meetingSelect = document.getElementById('actionMeeting');

        if (meetingSelect) {
            const previousValue = meetingSelect.value;

            meetingSelect.innerHTML =
                '<option value="">Select meeting</option>' +
                meetingsCache.map(meeting => `
                    <option value="${meeting.meetingId}">
                        ${esc(meeting.meetingTitle)} -
                        ${esc(meeting.meetingDate || '')}
                    </option>
                `).join('');

            if (meetingsCache.some(
                meeting => String(meeting.meetingId) === previousValue
            )) {
                meetingSelect.value = previousValue;
            }
        }

        refreshAssigneeOptions();
        renderActions(actionCache);

        // Status filter
        const filter = document.getElementById('actionFilter');

        if (filter && filter.dataset.listenerAttached !== 'true') {
            filter.dataset.listenerAttached = 'true';

            filter.addEventListener('change', event => {
                renderActions(actionCache, event.target.value);
            });
        }

        // Meeting selection
        if (meetingSelect &&
            meetingSelect.dataset.listenerAttached !== 'true') {

            meetingSelect.dataset.listenerAttached = 'true';

            meetingSelect.addEventListener(
                'change',
                refreshAssigneeOptions
            );
        }

        // Assign action form
        const form = document.getElementById('actionForm');

        if (form && form.dataset.listenerAttached !== 'true') {
            form.dataset.listenerAttached = 'true';

            form.addEventListener('submit', async event => {
                event.preventDefault();

                const button = form.querySelector(
                    'button[type="submit"]'
                );

                if (button) button.disabled = true;

                const data = Object.fromEntries(new FormData(form));

                data.meetingId = Number(data.meetingId);
                data.assignedTo = Number(data.assignedTo);

                try {
                    await api('/actions', {
                        method: 'POST',
                        body: JSON.stringify(data)
                    });

                    form.reset();

                    document.getElementById('actionMessage').textContent = '';

                    closeActionModal();

                    await loadActions();

                } catch (error) {
                    document.getElementById('actionMessage').textContent =
                        error.message;

                } finally {
                    if (button) button.disabled = false;
                }
            });
        }

        // Submit completed work form
        setupSubmitWorkForm();

        // Verify work form
        setupVerifyWorkForm();

    } catch (error) {
        console.error('Action loading error:', error);

        const body = document.getElementById('actionRows');

        if (body) {
            body.innerHTML = `
                <tr>
                    <td colspan="7">${esc(error.message)}</td>
                </tr>
            `;
        }
    }
}

// ---------------- ASSIGNEE DROPDOWN ----------------

function refreshAssigneeOptions() {
    const select = document.getElementById('assignedTo');
    const meetingSelect = document.getElementById('actionMeeting');
    const form = document.getElementById('actionForm');
    const message = document.getElementById('actionMessage');

    if (!select || !meetingSelect || !window.currentUser) return;

    const meeting = meetingsCache.find(
        item => String(item.meetingId) === String(meetingSelect.value)
    );

    const role = window.currentUser.role;

    let allowedRoles = [];

    if (meeting?.meetingType === 'PRINCIPAL_HOD_SECURITY'
        && role === 'SECURITY') {
        allowedRoles = ['HOD', 'FACULTY'];

    } else if (meeting?.meetingType === 'HOD_FACULTY'
        && role === 'HOD') {
        allowedRoles = ['FACULTY'];

    } else if (meeting?.meetingType === 'PRINCIPAL_HOD'
        && role === 'PRINCIPAL') {
        allowedRoles = ['HOD'];
    }

    const eligibleUsers = usersCache.filter(
        user => allowedRoles.includes(user.role)
    );

    select.innerHTML = '<option value="">Select assignee</option>';

    eligibleUsers.forEach(user => {
        const option = document.createElement('option');

        option.value = user.userId;
        option.textContent = `${user.name} (${user.role})`;

        select.appendChild(option);
    });

    const allowed = eligibleUsers.length > 0;

    if (form) {
        const button = form.querySelector('button[type="submit"]');

        if (button) button.disabled = !allowed;
    }

    if (message) {
        message.textContent = allowed
            ? ''
            : 'No eligible assignees for this meeting or your role cannot assign tasks.';
    }
}

// ---------------- RENDER ACTION TABLE ----------------

function renderActions(items, filter = 'ALL') {
    const body = document.getElementById('actionRows');

    if (!body) return;

    const user = window.currentUser;
    if (!user) return;

    let filtered = items;

    if (filter === 'OVERDUE') {
        filtered = items.filter(isOverdue);

    } else if (filter !== 'ALL') {
        filtered = items.filter(action => {
            if (filter === 'SUBMITTED') {
                return action.verificationStatus === 'SUBMITTED';
            }

            return action.status === filter;
        });
    }

    body.innerHTML = filtered.length
        ? filtered.map(action => {

            const meeting = meetingsCache.find(
                item => Number(item.meetingId) === Number(action.meetingId)
            );

            const isAssignee =
                Number(action.assignedTo) === Number(user.userId);

            const isVerifier =
                action.verifierRole === user.role;

            const isSubmitted =
                action.verificationStatus === 'SUBMITTED';

            let buttons = '';

            // Assignee can submit work
            if (isAssignee &&
                !['SUBMITTED', 'VERIFIED'].includes(
                    action.verificationStatus
                ) &&
                action.status !== 'COMPLETED') {

                buttons += `
                    <button class="secondary-btn"
                        onclick="openSubmitModal(${action.actionId})">
                        Submit Work
                    </button>
                `;
            }

            // Verifier can approve or reject
            if (isVerifier && isSubmitted) {
                buttons += `
                    <button class="primary-btn"
                        onclick="openVerifyModal(${action.actionId})">
                        Verify Work
                    </button>
                `;
            }

            const status = isOverdue(action)
                ? 'OVERDUE'
                : action.status;

            return `
                <tr>
                    <td>
                        <b>${esc(action.taskDescription)}</b>
                        <br>
                        <small>
                            Assigned by:
                            ${esc(action.assignedByName || '—')}
                        </small>
                    </td>

                    <td>${esc(meeting?.meetingTitle || '—')}</td>

                    <td>${esc(action.assignedToName || '—')}</td>

                    <td>${esc(action.deadline || '—')}</td>

                    <td>
                        <span class="status ${esc(status)}">
                            ${esc(status)}
                        </span>
                    </td>

                    <td>
                        ${esc(action.verificationStatus || 'NOT_SUBMITTED')}
                        ${action.verificationRemarks
                            ? '<br><small>' +
                              esc(action.verificationRemarks) +
                              '</small>'
                            : ''}
                    </td>

                    <td>${buttons || '—'}</td>
                </tr>
            `;
        }).join('')

        : '<tr><td colspan="7">No action items found.</td></tr>';
}

// =====================================================
// SUBMIT WORK MODAL
// =====================================================

function openSubmitModal(id) {
    const modal = document.getElementById('submitModal');

    document.getElementById('submitActionId').value = id;
    document.getElementById('completionRemarks').value = '';
    document.getElementById('submitMessage').textContent = '';

    modal?.classList.add('show');
}

function closeSubmitModal() {
    document.getElementById('submitModal')?.classList.remove('show');
}

function setupSubmitWorkForm() {
    const form = document.getElementById('submitWorkForm');

    if (!form || form.dataset.listenerAttached === 'true') return;

    form.dataset.listenerAttached = 'true';

    form.addEventListener('submit', async event => {
        event.preventDefault();

        const id = document.getElementById('submitActionId').value;
        const remarks = document.getElementById('completionRemarks').value.trim();
        const message = document.getElementById('submitMessage');

        if (!remarks) {
            message.textContent = 'Enter completion remarks.';
            return;
        }

        const button = form.querySelector('button[type="submit"]');
        if (button) button.disabled = true;

        try {
            await api('/actions/' + id + '/submit', {
                method: 'POST',
                body: JSON.stringify({
                    actionRemarks: remarks
                })
            });

            closeSubmitModal();

            await loadActions();

            alert('Work submitted successfully for verification.');

        } catch (error) {
            message.textContent = error.message;

        } finally {
            if (button) button.disabled = false;
        }
    });
}

// =====================================================
// VERIFY WORK MODAL
// =====================================================

function openVerifyModal(id) {
    document.getElementById('verifyActionId').value = id;
    document.getElementById('verificationRemarks').value = '';
    document.getElementById('verifyMessage').textContent = '';

    document.getElementById('verifyModal')?.classList.add('show');
}

function closeVerifyModal() {
    document.getElementById('verifyModal')?.classList.remove('show');
}

function setupVerifyWorkForm() {
    const form = document.getElementById('verifyWorkForm');

    if (!form || form.dataset.listenerAttached === 'true') return;

    form.dataset.listenerAttached = 'true';
}

async function verifyTask(decision) {
    const id = document.getElementById('verifyActionId').value;

    const remarks = document.getElementById(
        'verificationRemarks'
    ).value.trim();

    const message = document.getElementById('verifyMessage');

    if (decision === 'REJECT' && !remarks) {
        message.textContent = 'Please enter a rejection reason.';
        return;
    }

    try {
        await api('/actions/' + id + '/verify', {
            method: 'POST',
            body: JSON.stringify({
                decision: decision,
                remarks: remarks
            })
        });

        closeVerifyModal();

        await loadActions();

        alert(
            decision === 'APPROVE'
                ? 'Task approved successfully.'
                : 'Task rejected and returned for correction.'
        );

    } catch (error) {
        message.textContent = error.message;
    }
}

// ---------------- OLD ACTION HELPERS ----------------

async function updateAction(id, status) {
    try {
        await api('/actions/' + id, {
            method: 'PUT',
            body: JSON.stringify({ status })
        });

        await loadActions();

    } catch (error) {
        alert(error.message);
    }
}

async function addRemark(id) {
    const remark = prompt('Enter action taken remarks:');

    if (remark === null) return;

    try {
        await api('/actions/' + id, {
            method: 'PUT',
            body: JSON.stringify({ actionRemarks: remark })
        });

        await loadActions();

    } catch (error) {
        alert(error.message);
    }
}

// ---------------- ACTION MODAL ----------------

function openActionModal() {
    document.getElementById('actionMessage').textContent = '';
    document.getElementById('actionModal')?.classList.add('show');
    refreshAssigneeOptions();
}

function closeActionModal() {
    document.getElementById('actionModal')?.classList.remove('show');
}

// =====================================================
// ATR REPORTS
// =====================================================

async function loadReportOptions() {
    try {
        const meetings = await api('/meetings');

        meetingsCache = meetings;

        const select = document.getElementById('reportMeeting');
        if (!select) return;

        select.innerHTML =
            '<option value="">Select meeting...</option>' +
            meetings.map(meeting => `
                <option value="${meeting.meetingId}">
                    ${esc(meeting.meetingTitle)} -
                    ${esc(meeting.meetingDate || '')}
                </option>
            `).join('');

        if (select.dataset.listenerAttached !== 'true') {
            select.dataset.listenerAttached = 'true';

            select.addEventListener('change', () => {
                generateReport(select.value);
            });
        }

        const query = new URLSearchParams(location.search)
            .get('meetingId');

        if (query) {
            select.value = query;
            generateReport(query);
        }

    } catch (error) {
        console.error(error);
    }
}

async function generateReport(id) {
    if (!id) return;

    const area = document.getElementById('reportArea');
    if (!area) return;

    area.innerHTML = '<p class="muted">Generating report...</p>';

    try {
        const report = await api('/reports/' + id);

        const meeting = report.meeting;
        const minutes = report.minutes;

        area.innerHTML = `
            <div class="report-actions">
                <button class="secondary-btn"
                    onclick="window.print()">
                    Export / Save as PDF
                </button>
            </div>

            <div class="report-sheet">

                <div class="report-title">
                    <div class="eyebrow">COLLEGE MEETING TRACKER</div>
                    <h2>ACTION TAKEN REPORT</h2>
                    <p>${esc(meeting.department || 'Department')}</p>
                </div>

                <div class="report-meta">
                    <div><b>Meeting title:</b> ${esc(meeting.meetingTitle)}</div>
                    <div><b>Meeting type:</b> ${esc(typeName(meeting.meetingType))}</div>
                    <div><b>Date:</b> ${esc(meeting.meetingDate || '—')}</div>
                    <div><b>Time:</b> ${esc(meeting.meetingTime || '—')}</div>
                    <div><b>Venue:</b> ${esc(meeting.venue || '—')}</div>
                    <div><b>Department:</b> ${esc(meeting.department || '—')}</div>
                </div>

                <div class="report-kpis">
                    <div class="report-kpi">
                        <b>${report.total}</b>
                        <small>Total actions</small>
                    </div>
                    <div class="report-kpi">
                        <b>${report.completed}</b>
                        <small>Completed</small>
                    </div>
                    <div class="report-kpi">
                        <b>${report.inProgress}</b>
                        <small>In progress</small>
                    </div>
                    <div class="report-kpi">
                        <b>${report.pending}</b>
                        <small>Pending</small>
                    </div>
                    <div class="report-kpi">
                        <b>${report.overdue}</b>
                        <small>Overdue</small>
                    </div>
                </div>

                <h3>Meeting agenda</h3>
                <p>${esc(meeting.agenda || '—')}</p>

                <h3>Minutes of Meeting</h3>
                <p><b>Discussion:</b> ${esc(minutes?.discussion || 'Not recorded')}</p>
                <p><b>Decisions:</b> ${esc(minutes?.decision || 'Not recorded')}</p>
                <p><b>Summary:</b> ${esc(minutes?.summary || 'Not recorded')}</p>

                <h3>Action taken details</h3>

                <table>
                    <thead>
                        <tr>
                            <th>RESPONSIBLE PERSON</th>
                            <th>TASK DESCRIPTION</th>
                            <th>DEADLINE</th>
                            <th>STATUS</th>
                            <th>REMARKS</th>
                        </tr>
                    </thead>

                    <tbody>
                        ${report.actions.length
                            ? report.actions.map(action => `
                                <tr>
                                    <td>${esc(action.assignedToName || '—')}</td>
                                    <td>${esc(action.taskDescription)}</td>
                                    <td>${esc(action.deadline || '—')}</td>
                                    <td>${esc(isOverdue(action) ? 'OVERDUE' : action.status)}</td>
                                    <td>
                                        ${esc(action.actionRemarks || '—')}
                                        ${action.verificationRemarks
                                            ? '<br><b>Verification:</b> ' +
                                              esc(action.verificationRemarks)
                                            : ''}
                                    </td>
                                </tr>
                            `).join('')
                            : '<tr><td colspan="5">No action items assigned.</td></tr>'
                        }
                    </tbody>
                </table>

                <p style="margin-top:35px;font-size:11px;color:#7e8ba0">
                    Prepared on ${new Date().toLocaleDateString()}
                    · Reviewed by: ____________________
                    · Signature: ____________________
                </p>

            </div>
        `;

    } catch (error) {
        area.textContent = error.message;
    }
}

// =====================================================
// MINUTES AND PARTICIPANTS
// =====================================================

async function loadMinutesWorkspace() {
    try {
        const [meetings, users] = await Promise.all([
            api('/meetings'),
            api('/users')
        ]);

        meetingsCache = meetings;
        usersCache = users.filter(user => user.role !== 'STUDENT');

        const select = document.getElementById('minutesMeeting');

        if (!select) return;

        select.innerHTML =
            '<option value="">Select meeting...</option>' +
            meetings.map(meeting => `
                <option value="${meeting.meetingId}">
                    ${esc(meeting.meetingTitle)} -
                    ${esc(meeting.meetingDate || '')}
                </option>
            `).join('');

        if (select.dataset.listenerAttached !== 'true') {
            select.dataset.listenerAttached = 'true';

            select.addEventListener('change', () => {
                loadMeetingMinutes(select.value);
            });
        }

        const query = new URLSearchParams(location.search)
            .get('meetingId');

        if (query) {
            select.value = query;
            await loadMeetingMinutes(query);
        }

        const form = document.getElementById('minutesForm');

        if (form && form.dataset.listenerAttached !== 'true') {
            form.dataset.listenerAttached = 'true';

            form.addEventListener('submit', async event => {
                event.preventDefault();

                if (!select.value) {
                    alert('Select a meeting first.');
                    return;
                }

                const data = Object.fromEntries(
                    new FormData(event.target)
                );

                data.meetingId = Number(select.value);

                try {
                    await api('/minutes', {
                        method: 'POST',
                        body: JSON.stringify(data)
                    });

                    document.getElementById('minutesMessage').textContent =
                        'Minutes saved successfully.';

                } catch (error) {
                    document.getElementById('minutesMessage').textContent =
                        error.message;
                }
            });
        }

        const saveButton = document.getElementById('saveParticipants');

        if (saveButton &&
            saveButton.dataset.listenerAttached !== 'true') {

            saveButton.dataset.listenerAttached = 'true';

            saveButton.addEventListener('click', async () => {

                if (!select.value) {
                    alert('Select a meeting first.');
                    return;
                }

                const ids = [
                    ...document.querySelectorAll(
                        '#participantList input:checked'
                    )
                ].map(input => Number(input.value));

                try {
                    await api('/participants/' + select.value, {
                        method: 'POST',
                        body: JSON.stringify(ids)
                    });

                    document.getElementById('participantMessage').textContent =
                        'Participants saved successfully.';

                } catch (error) {
                    document.getElementById('participantMessage').textContent =
                        error.message;
                }
            });
        }

    } catch (error) {
        console.error('Minutes loading error:', error);
    }
}

async function loadMeetingMinutes(id) {
    if (!id) return;

    try {
        const meetingMinutes = await api('/minutes/' + id);

        const form = document.getElementById('minutesForm');

        if (form) {
            form.elements.discussion.value =
                meetingMinutes.discussion || '';

            form.elements.decision.value =
                meetingMinutes.decision || '';

            form.elements.summary.value =
                meetingMinutes.summary || '';
        }

        const selected = await api('/participants/' + id);

        const selectedIds = selected.map(
            participant => Number(participant.userId)
        );

        const list = document.getElementById('participantList');

        if (!list) return;

        list.innerHTML = usersCache
            .filter(user => user.role !== 'STUDENT')
            .map(user => `
                <label class="participant-option">
                    <input
                        type="checkbox"
                        value="${user.userId}"
                        ${selectedIds.includes(Number(user.userId))
                            ? 'checked'
                            : ''}>

                    <span>
                        <b>${esc(user.name)}</b>
                        <small>
                            ${esc(user.role)} ·
                            ${esc(user.department || '')}
                        </small>
                    </span>
                </label>
            `).join('');

    } catch (error) {
        const list = document.getElementById('participantList');

        if (list) list.textContent = error.message;
    }
}
