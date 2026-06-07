const state = {
  authMode: "login",
  token: localStorage.getItem("lifeAssistantToken") || "",
  user: JSON.parse(localStorage.getItem("lifeAssistantUser") || "null"),
  view: "dashboard",
  chatSessionId: null,
  sessions: [],
  messages: [],
  todos: [],
  events: [],
  todayEvents: [],
  monthEvents: [],
  calendarMonth: "",
  summary: null,
  categories: []
};

const $ = (selector) => document.querySelector(selector);
const $$ = (selector) => Array.from(document.querySelectorAll(selector));

const today = new Date();
const todayDate = formatDate(today);
const currentMonth = formatMonth(today);
state.calendarMonth = currentMonth;

$("#calendarDate").value = todayDate;
$("#billDate").value = todayDate;
$("#billMonth").value = currentMonth;

function toLocalDateTime(value) {
  return value || null;
}

function pad(value) {
  return String(value).padStart(2, "0");
}

function formatDate(date) {
  return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())}`;
}

function formatMonth(date) {
  return `${date.getFullYear()}-${pad(date.getMonth() + 1)}`;
}

function parseDate(value) {
  const [year, month, day] = value.split("-").map(Number);
  return new Date(year, month - 1, day);
}

function sameMonth(date, month) {
  return formatMonth(date) === month;
}

function displayDate(value) {
  const date = parseDate(value);
  return `${date.getFullYear()}年${date.getMonth() + 1}月${date.getDate()}日`;
}

function money(value) {
  return Number(value || 0).toFixed(2);
}

function toast(message) {
  const el = $("#toast");
  el.textContent = message;
  el.classList.remove("hidden");
  window.clearTimeout(toast.timer);
  toast.timer = window.setTimeout(() => el.classList.add("hidden"), 2600);
}

async function api(path, options = {}) {
  const headers = {
    "Content-Type": "application/json",
    ...(options.headers || {})
  };
  if (state.token) {
    headers.Authorization = `Bearer ${state.token}`;
  }
  const response = await fetch(path, { ...options, headers });
  const text = await response.text();
  const payload = text ? JSON.parse(text) : null;
  if (!response.ok || (payload && payload.code !== 0)) {
    throw new Error((payload && payload.message) || `请求失败：${response.status}`);
  }
  return payload ? payload.data : null;
}

async function apiForm(path, formData) {
  const headers = {};
  if (state.token) {
    headers.Authorization = `Bearer ${state.token}`;
  }
  const response = await fetch(path, { method: "POST", headers, body: formData });
  const text = await response.text();
  let payload = null;
  try {
    payload = text ? JSON.parse(text) : null;
  } catch (error) {
    if (response.status === 413) {
      throw new Error("文件太大，当前最大支持 50MB");
    }
    throw new Error(`服务器返回了非 JSON 响应，HTTP ${response.status}`);
  }
  if (!response.ok || payload.code !== 0) {
    throw new Error(payload.message || `请求失败：${response.status}`);
  }
  return payload.data;
}

function setAuth(data) {
  state.token = data.token;
  state.user = data.user;
  localStorage.setItem("lifeAssistantToken", data.token);
  localStorage.setItem("lifeAssistantUser", JSON.stringify(data.user));
  renderShell();
}

function clearAuth() {
  state.token = "";
  state.user = null;
  state.chatSessionId = null;
  localStorage.removeItem("lifeAssistantToken");
  localStorage.removeItem("lifeAssistantUser");
  renderShell();
}

function renderShell() {
  const loggedIn = Boolean(state.token);
  $("#authPanel").classList.toggle("hidden", loggedIn);
  $("#workspace").classList.toggle("hidden", !loggedIn);
  $("#logoutBtn").classList.toggle("hidden", !loggedIn);
  $("#currentUser").textContent = loggedIn ? (state.user?.nickname || state.user?.username || "已登录") : "未登录";
  if (loggedIn) {
    loadAll();
  }
}

function setView(view) {
  state.view = view;
  localStorage.setItem("lifeAssistantView", view);
  const titles = {
    dashboard: ["总览", "查看今天的待办、日程和本月账单。"],
    assistant: ["助手", "与 DeepSeek 聊天，也可以用指令写入待办、日程和账单。"],
    import: ["导入", "让 DeepSeek 从文字或文档中提取待办、日程和账单。"],
    todo: ["待办", "新增、完成或取消你的待办事项。"],
    calendar: ["日程", "按日期管理日程安排。"],
    bill: ["账单", "记录收入支出并查看月度分类统计。"]
  };
  $$(".nav-item").forEach((item) => item.classList.toggle("active", item.dataset.view === view));
  $$(".view").forEach((panel) => panel.classList.toggle("active", panel.dataset.viewPanel === view));
  $("#viewTitle").textContent = titles[view][0];
  $("#viewSubtitle").textContent = titles[view][1];
}

function renderTodos() {
  const pending = state.todos.filter((todo) => todo.status === "PENDING");
  const statusFilter = $("#todoStatusFilter").value;
  const visibleTodos = statusFilter ? state.todos.filter((todo) => todo.status === statusFilter) : state.todos;
  $("#pendingCount").textContent = pending.length;
  $("#todoList").innerHTML = visibleTodos.length ? visibleTodos.map(todoItem).join("") : empty("暂无待办");
  $("#dashboardTodos").innerHTML = pending.slice(0, 5).map(todoItem).join("") || empty("暂无待处理待办");
  renderSelectedDayTodos();
  renderCalendarGrid();
}

function todoItem(todo) {
  const done = todo.status === "DONE";
  return `
    <article class="item">
      <div class="item-row">
        <div>
          <div class="item-title">${escapeHtml(todo.title)}</div>
          <div class="item-meta">
            <span class="pill">${statusText(todo.status)}</span>
            <span>优先级 ${todo.priority || 3}</span>
            ${todo.dueTime ? `<span>截止 ${todo.dueTime.replace("T", " ")}</span>` : ""}
          </div>
        </div>
        <div class="item-actions">
          ${done ? "" : `<button class="secondary" data-action="todo-done" data-id="${todo.id}" type="button">完成</button>`}
          <button class="danger" data-action="todo-delete" data-id="${todo.id}" type="button">删除</button>
        </div>
      </div>
      ${todo.description ? `<div class="item-meta">${escapeHtml(todo.description)}</div>` : ""}
    </article>`;
}

function renderEvents() {
  $("#selectedEventCount").textContent = state.events.length;
  $("#calendarList").innerHTML = state.events.length ? state.events.map(eventItem).join("") : empty("暂无日程");
  renderSelectedDayTodos();
  renderCalendarGrid();
}

function renderDashboardEvents() {
  $("#todayEventCount").textContent = state.todayEvents.length;
  $("#dashboardEvents").innerHTML = state.todayEvents.slice(0, 5).map(eventItem).join("") || empty("今天暂无日程");
}

function eventItem(event) {
  return `
    <article class="item">
      <div class="item-row">
        <div>
          <div class="item-title">${escapeHtml(event.title)}</div>
          <div class="item-meta">
            <span>${event.startTime.replace("T", " ")} - ${event.endTime.replace("T", " ")}</span>
            ${event.location ? `<span>${escapeHtml(event.location)}</span>` : ""}
          </div>
        </div>
        <div class="item-actions">
          <button class="danger" data-action="event-delete" data-id="${event.id}" type="button">删除</button>
        </div>
      </div>
      ${event.description ? `<div class="item-meta">${escapeHtml(event.description)}</div>` : ""}
    </article>`;
}

function renderBills() {
  const summary = state.summary || {};
  $("#monthExpense").textContent = money(summary.totalExpense);
  $("#monthBalance").textContent = money(summary.balance);
  $("#billIncome").textContent = money(summary.totalIncome);
  $("#billExpense").textContent = money(summary.totalExpense);
  $("#billBalance").textContent = money(summary.balance);
  $("#categoryList").innerHTML = state.categories.length
    ? state.categories.map((item) => `
      <article class="item">
        <div class="item-row">
          <div class="item-title">${escapeHtml(item.category)}</div>
          <strong>${money(item.totalAmount)}</strong>
        </div>
      </article>`).join("")
    : empty("暂无分类统计");
}

function renderCalendarGrid() {
  const grid = $("#calendarGrid");
  if (!grid) return;

  const selectedDate = $("#calendarDate").value || todayDate;
  const monthStart = parseDate(`${state.calendarMonth}-01`);
  const monthTitle = `${monthStart.getFullYear()}年${monthStart.getMonth() + 1}月`;
  $("#calendarMonthTitle").textContent = monthTitle;
  $("#selectedDayTitle").textContent = displayDate(selectedDate);

  const firstDay = new Date(monthStart);
  const mondayOffset = (firstDay.getDay() + 6) % 7;
  const gridStart = new Date(firstDay);
  gridStart.setDate(firstDay.getDate() - mondayOffset);

  const eventsByDate = groupByDate(state.monthEvents, "startTime");
  const todosByDate = groupByDate(state.todos.filter((todo) => todo.dueTime && todo.status === "PENDING"), "dueTime");
  const cells = [];

  for (let index = 0; index < 42; index += 1) {
    const cellDate = new Date(gridStart);
    cellDate.setDate(gridStart.getDate() + index);
    const dateKey = formatDate(cellDate);
    const dayEvents = eventsByDate[dateKey] || [];
    const dayTodos = todosByDate[dateKey] || [];
    const count = dayEvents.length + dayTodos.length;
    const classes = [
      "calendar-day",
      sameMonth(cellDate, state.calendarMonth) ? "" : "muted-day",
      dateKey === todayDate ? "today" : "",
      dateKey === selectedDate ? "selected" : "",
      count ? "has-plan" : ""
    ].filter(Boolean).join(" ");

    cells.push(`
      <button class="${classes}" type="button" data-calendar-date="${dateKey}">
        <span class="day-number">${cellDate.getDate()}</span>
        <span class="day-marks">
          ${dayEvents.length ? `<span class="mark event">${dayEvents.length}日程</span>` : ""}
          ${dayTodos.length ? `<span class="mark todo">${dayTodos.length}待办</span>` : ""}
        </span>
      </button>
    `);
  }

  grid.innerHTML = cells.join("");
}

function renderSelectedDayTodos() {
  const selectedDate = $("#calendarDate").value || todayDate;
  const todos = state.todos
    .filter((todo) => todo.dueTime && todo.dueTime.slice(0, 10) === selectedDate && todo.status === "PENDING")
    .sort((a, b) => String(a.dueTime).localeCompare(String(b.dueTime)));
  $("#selectedTodoCount").textContent = todos.length;
  $("#calendarTodoList").innerHTML = todos.length ? todos.map(todoItem).join("") : empty("当天暂无待办");
}

function groupByDate(items, field) {
  return (items || []).reduce((map, item) => {
    const value = item[field];
    if (!value) return map;
    const date = value.slice(0, 10);
    map[date] = map[date] || [];
    map[date].push(item);
    return map;
  }, {});
}

function renderSessions() {
  $("#sessionList").innerHTML = state.sessions.length
    ? state.sessions.map((session) => `
      <button class="session-item ${session.id === state.chatSessionId ? "active" : ""}" data-session-id="${session.id}" type="button">
        <div class="item-title">${escapeHtml(session.title)}</div>
        <div class="item-meta">${session.lastMessageAt ? session.lastMessageAt.replace("T", " ") : ""}</div>
      </button>`).join("")
    : empty("暂无会话");
}

function renderMessages() {
  $("#messageList").innerHTML = state.messages.length
    ? state.messages.map((message) => `
      <div class="message ${message.role === "USER" ? "user" : "assistant"}">${escapeHtml(message.content)}</div>`).join("")
    : empty("可以直接聊天，或输入：待办: 买菜 2026-06-06T18:00");
  $("#messageList").scrollTop = $("#messageList").scrollHeight;
}

function renderImportResult(result) {
  if (!result) {
    $("#importResult").innerHTML = empty("暂无分析结果");
    return;
  }
  $("#importResult").innerHTML = `
    <article class="item">
      <div class="item-title">${escapeHtml(result.summary || "已完成分析")}</div>
      <div class="item-meta">
        <span class="pill">${escapeHtml(result.modelName || "")}</span>
        <span>${result.autoApplied ? "已自动写入" : "仅生成建议"}</span>
      </div>
    </article>
    <div class="result-grid">
      <div class="metric"><span>待办建议/已创建</span><strong>${(result.todos || []).length}/${(result.createdTodos || []).length}</strong></div>
      <div class="metric"><span>日程建议/已创建</span><strong>${(result.calendars || []).length}/${(result.createdCalendars || []).length}</strong></div>
      <div class="metric"><span>账单建议/已创建</span><strong>${(result.bills || []).length}/${(result.createdBills || []).length}</strong></div>
    </div>
    ${renderSuggestionGroup("待办", result.todos, item => `${item.title || ""}${item.dueTime ? " - " + item.dueTime.replace("T", " ") : ""}`)}
    ${renderSuggestionGroup("日程", result.calendars, item => `${item.title || ""}${item.startTime ? " - " + item.startTime.replace("T", " ") : ""}`)}
    ${renderSuggestionGroup("账单", result.bills, item => `${item.category || ""} ${item.amount || ""} ${item.type || ""}`)}
    ${renderSuggestionGroup("提醒", result.warnings, item => item)}
  `;
}

function renderImportError(message) {
  $("#importResult").innerHTML = `
    <article class="item">
      <div class="item-title">分析状态</div>
      <div class="item-meta">${escapeHtml(message)}</div>
    </article>
  `;
}

function renderSuggestionGroup(title, items, formatter) {
  const list = items || [];
  if (!list.length) return "";
  return `
    <article class="item">
      <div class="item-title">${title}</div>
      <div class="item-meta">${list.map(item => `<span class="pill">${escapeHtml(formatter(item))}</span>`).join("")}</div>
    </article>`;
}

function statusText(status) {
  return {
    PENDING: "待处理",
    DONE: "已完成",
    CANCELLED: "已取消",
    ACTIVE: "有效"
  }[status] || status;
}

function empty(text) {
  return `<div class="empty">${text}</div>`;
}

function escapeHtml(value) {
  return String(value || "")
    .replaceAll("&", "&amp;")
    .replaceAll("<", "&lt;")
    .replaceAll(">", "&gt;")
    .replaceAll('"', "&quot;")
    .replaceAll("'", "&#039;");
}

async function loadTodos() {
  state.todos = await api("/api/todo/list");
  renderTodos();
}

async function loadEvents(date = $("#calendarDate").value || todayDate) {
  $("#calendarDate").value = date;
  const nextMonth = date.slice(0, 7);
  if (state.calendarMonth !== nextMonth) {
    state.calendarMonth = nextMonth;
    await loadMonthEvents(nextMonth);
  }
  state.events = await api(`/api/calendar/day?date=${date}`);
  if (date === todayDate) {
    state.todayEvents = state.events;
    renderDashboardEvents();
  }
  renderEvents();
}

async function loadMonthEvents(month = state.calendarMonth) {
  state.calendarMonth = month;
  state.monthEvents = await api(`/api/calendar/month?month=${month}`);
  renderCalendarGrid();
}

async function loadTodayEvents() {
  state.todayEvents = await api("/api/calendar/today");
  renderDashboardEvents();
}

async function loadBills(month = $("#billMonth").value || currentMonth) {
  $("#billMonth").value = month;
  const [summary, categories] = await Promise.all([
    api(`/api/bill/monthly-summary?month=${month}`),
    api(`/api/bill/category-summary?month=${month}`)
  ]);
  state.summary = summary;
  state.categories = categories || [];
  renderBills();
}

async function loadSessions() {
  state.sessions = await api("/api/chat/sessions");
  if (!state.chatSessionId && state.sessions.length) {
    state.chatSessionId = state.sessions[0].id;
  }
  renderSessions();
  if (state.chatSessionId) {
    await loadMessages(state.chatSessionId);
  } else {
    state.messages = [];
    renderMessages();
  }
}

async function loadMessages(sessionId) {
  state.chatSessionId = Number(sessionId);
  state.messages = await api(`/api/chat/sessions/${sessionId}/messages`);
  renderSessions();
  renderMessages();
}

async function loadAll() {
  try {
    await Promise.all([loadTodos(), loadTodayEvents(), loadMonthEvents(), loadEvents(), loadBills(), loadSessions()]);
  } catch (error) {
    toast(error.message);
  }
}

$("#authForm").addEventListener("submit", async (event) => {
  event.preventDefault();
  const username = $("#authUsername").value.trim();
  const password = $("#authPassword").value;
  const nickname = $("#authNickname").value.trim() || username;
  const body = state.authMode === "register" ? { username, password, nickname } : { username, password };
  try {
    const data = await api(`/api/auth/${state.authMode}`, { method: "POST", body: JSON.stringify(body) });
    setAuth(data);
    toast("登录成功");
  } catch (error) {
    toast(error.message);
  }
});

$$(".segment").forEach((button) => {
  button.addEventListener("click", () => {
    state.authMode = button.dataset.authMode;
    $$(".segment").forEach((item) => item.classList.toggle("active", item === button));
    $("#nicknameWrap").classList.toggle("hidden", state.authMode !== "register");
  });
});

$$(".nav-item").forEach((button) => button.addEventListener("click", () => setView(button.dataset.view)));
document.addEventListener("submit", (event) => event.preventDefault());
$("#logoutBtn").addEventListener("click", clearAuth);
$("#refreshBtn").addEventListener("click", loadAll);
$("#todoStatusFilter").addEventListener("change", renderTodos);
$("#loadDayBtn").addEventListener("click", () => loadEvents());
$("#calendarDate").addEventListener("change", () => loadEvents($("#calendarDate").value || todayDate));
$("#loadTodayBtn").addEventListener("click", () => loadEvents(todayDate));
$("#prevMonthBtn").addEventListener("click", () => shiftCalendarMonth(-1));
$("#nextMonthBtn").addEventListener("click", () => shiftCalendarMonth(1));
$("#loadBillSummaryBtn").addEventListener("click", () => loadBills());
$("#newChatBtn").addEventListener("click", () => {
  state.chatSessionId = null;
  state.messages = [];
  renderSessions();
  renderMessages();
});

$("#todoForm").addEventListener("submit", async (event) => {
  event.preventDefault();
  try {
    await api("/api/todo", {
      method: "POST",
      body: JSON.stringify({
        title: $("#todoTitle").value.trim(),
        description: $("#todoDescription").value.trim() || null,
        dueTime: toLocalDateTime($("#todoDueTime").value),
        priority: Number($("#todoPriority").value)
      })
    });
    event.target.reset();
    $("#todoPriority").value = "3";
    await loadTodos();
    toast("待办已新增");
  } catch (error) {
    toast(error.message);
  }
});

$("#calendarForm").addEventListener("submit", async (event) => {
  event.preventDefault();
  try {
    await api("/api/calendar", {
      method: "POST",
      body: JSON.stringify({
        title: $("#eventTitle").value.trim(),
        description: $("#eventDescription").value.trim() || null,
        startTime: toLocalDateTime($("#eventStart").value),
        endTime: toLocalDateTime($("#eventEnd").value),
        location: $("#eventLocation").value.trim() || null
      })
    });
    event.target.reset();
    await loadMonthEvents($("#calendarDate").value.slice(0, 7));
    await loadEvents();
    toast("日程已新增");
  } catch (error) {
    toast(error.message);
  }
});

$("#billForm").addEventListener("submit", async (event) => {
  event.preventDefault();
  try {
    await api("/api/bill", {
      method: "POST",
      body: JSON.stringify({
        billDate: $("#billDate").value,
        category: $("#billCategory").value.trim(),
        amount: $("#billAmount").value,
        type: $("#billType").value,
        merchant: $("#billMerchant").value.trim() || null,
        paymentMethod: $("#billPaymentMethod").value.trim() || null,
        note: $("#billNote").value.trim() || null
      })
    });
    event.target.reset();
    $("#billDate").value = todayDate;
    await loadBills();
    toast("账单已新增");
  } catch (error) {
    toast(error.message);
  }
});

$("#chatForm").addEventListener("submit", async (event) => {
  event.preventDefault();
  const content = $("#chatInput").value.trim();
  if (!content) return;
  try {
    const reply = await api("/api/chat/send", {
      method: "POST",
      body: JSON.stringify({ sessionId: state.chatSessionId, content })
    });
    state.chatSessionId = reply.session.id;
    state.messages = [...state.messages, reply.userMessage, reply.assistantMessage];
    $("#chatInput").value = "";
    await Promise.all([loadSessions(), loadTodos(), loadEvents(), loadBills()]);
    renderMessages();
  } catch (error) {
    toast(error.message);
  }
});

$("#textImportForm").addEventListener("submit", async (event) => {
  event.preventDefault();
  const content = $("#importText").value.trim();
  if (!content) {
    toast("请先输入要分析的文字");
    return;
  }
  try {
    const result = await api("/api/import/analyze-text", {
      method: "POST",
      body: JSON.stringify({ content, sourceName: "web-text", autoApply: $("#textAutoApply").checked })
    });
    renderImportResult(result);
    await loadAll();
    toast("文字分析完成");
  } catch (error) {
    toast(error.message);
  }
});

$("#fileImportForm").addEventListener("submit", async (event) => {
  event.preventDefault();
  setView("import");
  const file = $("#importFile").files[0];
  if (!file) {
    renderImportError("请先选择文件");
    toast("请先选择文件");
    return;
  }
  const formData = new FormData();
  const description = $("#fileDescription").value.trim();
  formData.append("file", file);
  formData.append("description", description);
  formData.append("autoApply", $("#fileAutoApply").checked ? "true" : "false");
  try {
    renderImportError("正在分析文件...");
    const result = await apiForm("/api/import/analyze-file", formData);
    renderImportResult(result);
    await loadAll();
    setView("import");
    toast("文件分析完成");
  } catch (error) {
    renderImportError(error.message);
    toast(error.message);
  }
});

document.addEventListener("click", async (event) => {
  const calendarDay = event.target.closest("[data-calendar-date]");
  if (calendarDay) {
    try {
      await loadEvents(calendarDay.dataset.calendarDate);
    } catch (error) {
      toast(error.message);
    }
    return;
  }

  const sessionButton = event.target.closest("[data-session-id]");
  if (sessionButton) {
    try {
      await loadMessages(sessionButton.dataset.sessionId);
    } catch (error) {
      toast(error.message);
    }
    return;
  }

  const button = event.target.closest("[data-action]");
  if (!button) return;
  const id = button.dataset.id;
  try {
    if (button.dataset.action === "todo-done") {
      await api(`/api/todo/${id}`, { method: "PUT", body: JSON.stringify({ status: "DONE" }) });
      await loadTodos();
      renderSelectedDayTodos();
      renderCalendarGrid();
      toast("待办已完成");
    }
    if (button.dataset.action === "todo-delete") {
      await api(`/api/todo/${id}`, { method: "DELETE", headers: {} });
      await loadTodos();
      renderSelectedDayTodos();
      renderCalendarGrid();
      toast("待办已删除");
    }
    if (button.dataset.action === "event-delete") {
      await api(`/api/calendar/${id}`, { method: "DELETE", headers: {} });
      await loadMonthEvents($("#calendarDate").value.slice(0, 7));
      await loadEvents();
      toast("日程已删除");
    }
  } catch (error) {
    toast(error.message);
  }
});

async function shiftCalendarMonth(delta) {
  const current = parseDate(`${state.calendarMonth}-01`);
  const next = new Date(current.getFullYear(), current.getMonth() + delta, 1);
  const nextMonth = formatMonth(next);
  state.calendarMonth = nextMonth;
  await loadMonthEvents(nextMonth);
  await loadEvents(`${nextMonth}-01`);
}

setView(localStorage.getItem("lifeAssistantView") || "dashboard");
renderImportResult(null);
renderShell();
