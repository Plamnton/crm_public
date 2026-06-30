// estado principal de la pantalla.
// acá guardamos lo que el panel necesita para pintar todo sin frameworks:
// sesión, leads, filtros, usuarios, plantillas y selección actual.
const state = {
  session: null,
  leads: [],
  filteredLeads: [],
  users: [],
  invitations: [],
  assignees: [],
  messageTemplates: [],
  suggestedTemplates: [],
  templateUnlockedLeadIds: [],
  selectedLeadId: null,
  authMode: "login",
  detailTab: "details",
  mobilePane: "list",
  authLoading: false,
  autoRefreshTimer: null,
  lastRenderedLeadId: null,
  lastRenderedMessageCount: 0,
};

const AUTO_REFRESH_INTERVAL_MS = 5000;

// catálogos fijos del formulario del presupuesto.
const enums = {
  status: ["NEW", "QUALIFIED", "PROPOSAL_READY", "NEGOTIATION", "WON", "LOST"],
  urgency: ["LOW", "MEDIUM", "HIGH", "CRITICAL"],
  classification: ["COLD", "WARM", "HOT", "VIP"],
  priority: ["LOW", "MEDIUM", "HIGH", "URGENT"],
};

// pasamos códigos internos a etiquetas más legibles.
const translations = {
  NEW: "Nuevo",
  QUALIFIED: "Calificado",
  PROPOSAL_READY: "Propuesta lista",
  NEGOTIATION: "Negociación",
  WON: "Ganado",
  LOST: "Perdido",
  LOW: "Baja",
  MEDIUM: "Media",
  HIGH: "Alta",
  CRITICAL: "Crítica",
  URGENT: "Urgente",
  COLD: "Frío",
  WARM: "Tibio",
  HOT: "Caliente",
  VIP: "VIP",
  JUNIOR: "Junior",
  SENIOR: "Senior",
  ADMIN: "Administrador",
};

// referencias a nodos del dom.
// las juntamos en un solo objeto para no buscar elementos a cada rato.
const elements = {
  authGate: document.getElementById("authGate"),
  sellerApp: document.getElementById("sellerApp"),
  authTitle: document.getElementById("authTitle"),
  authSubtitle: document.getElementById("authSubtitle"),
  authStatus: document.getElementById("authStatus"),
  authError: document.getElementById("authError"),
  loginSection: document.getElementById("loginSection"),
  registerSection: document.getElementById("registerSection"),
  loginForm: document.getElementById("loginForm"),
  registerForm: document.getElementById("registerForm"),
  showLoginButton: document.getElementById("showLoginButton"),
  showRegisterButton: document.getElementById("showRegisterButton"),
  currentUserName: document.getElementById("currentUserName"),
  currentUserRole: document.getElementById("currentUserRole"),
  logoutButton: document.getElementById("logoutButton"),
  deleteAccountButton: document.getElementById("deleteAccountButton"),
  adminSection: document.getElementById("adminSection"),
  invitationForm: document.getElementById("invitationForm"),
  invitationList: document.getElementById("invitationList"),
  userList: document.getElementById("userList"),
  conversationList: document.getElementById("conversationList"),
  leadCount: document.getElementById("leadCount"),
  refreshButton: document.getElementById("refreshButton"),
  statusFilter: document.getElementById("statusFilter"),
  urgencyFilter: document.getElementById("urgencyFilter"),
  roleFilterGroup: document.getElementById("roleFilterGroup"),
  roleFilter: document.getElementById("roleFilter"),
  responseFilter: document.getElementById("responseFilter"),
  detailEmpty: document.getElementById("detailEmpty"),
  detailContent: document.getElementById("detailContent"),
  detailTitle: document.getElementById("detailTitle"),
  backToLeadsButton: document.getElementById("backToLeadsButton"),
  detailFlags: document.getElementById("detailFlags"),
  quoteForm: document.getElementById("quoteForm"),
  itemsContainer: document.getElementById("itemsContainer"),
  addItemButton: document.getElementById("addItemButton"),
  saveQuoteButton: document.getElementById("saveQuoteButton"),
  downloadPdfButton: document.getElementById("downloadPdfButton"),
  sendPdfToChatButton: document.getElementById("sendPdfToChatButton"),
  deleteLeadButton: document.getElementById("deleteLeadButton"),
  claimLeadButton: document.getElementById("claimLeadButton"),
  releaseLeadButton: document.getElementById("releaseLeadButton"),
  assignmentSection: document.getElementById("assignmentSection"),
  assignUserSelect: document.getElementById("assignUserSelect"),
  assignLeadButton: document.getElementById("assignLeadButton"),
  templateForm: document.getElementById("templateForm"),
  templateName: document.getElementById("templateName"),
  templateBody: document.getElementById("templateBody"),
  templateList: document.getElementById("templateList"),
  suggestedTemplateList: document.getElementById("suggestedTemplateList"),
  replyContent: document.getElementById("replyContent"),
  sendReplyButton: document.getElementById("sendReplyButton"),
  messagesList: document.getElementById("messagesList"),
  chatContactName: document.getElementById("chatContactName"),
  chatContactPhone: document.getElementById("chatContactPhone"),
  chatDiagnosticBox: document.getElementById("chatDiagnosticBox"),
  detailsTabButton: document.getElementById("detailsTabButton"),
  chatTabButton: document.getElementById("chatTabButton"),
  webQuoteDetailsSection: document.getElementById("webQuoteDetailsSection"),
  webQuoteDetailsList: document.getElementById("webQuoteDetailsList"),
  toast: document.getElementById("toast"),
};

document.addEventListener("DOMContentLoaded", async () => {
  populateFixedSelects();
  wireEvents();
  wirePasswordToggles();
  document.addEventListener("visibilitychange", syncAutoRefresh);
  window.addEventListener("resize", syncMobilePane);
  registerServiceWorker();
  await refreshSession();
});

// conecta botones, formularios y filtros con sus acciones.
function wireEvents() {
  elements.loginForm.addEventListener("submit", login);
  elements.registerForm.addEventListener("submit", register);
  elements.showLoginButton.addEventListener("click", () => {
    state.authMode = "login";
    clearAuthError();
    elements.loginSection.classList.remove("hidden");
    elements.registerSection.classList.add("hidden");
  });
  elements.showRegisterButton.addEventListener("click", () => {
    state.authMode = "register";
    clearAuthError();
    elements.loginSection.classList.add("hidden");
    elements.registerSection.classList.remove("hidden");
  });
  elements.logoutButton.addEventListener("click", logout);
  elements.deleteAccountButton?.addEventListener("click", deleteOwnAccount);
  elements.backToLeadsButton?.addEventListener("click", showLeadListPane);
  elements.refreshButton.addEventListener("click", loadDashboardData);
  elements.deleteLeadButton?.addEventListener("click", deleteLead);
  elements.detailsTabButton?.addEventListener("click", () =>
    setDetailTab("details"),
  );
  elements.chatTabButton?.addEventListener("click", () => setDetailTab("chat"));
  elements.addItemButton.addEventListener("click", () => addItemRow());
  elements.saveQuoteButton.addEventListener("click", saveQuote);
  elements.downloadPdfButton.addEventListener("click", openPdf);
  elements.sendPdfToChatButton?.addEventListener("click", sendPdfToChat);
  elements.claimLeadButton.addEventListener("click", claimLead);
  elements.releaseLeadButton.addEventListener("click", releaseLead);
  elements.assignLeadButton.addEventListener("click", assignLead);
  elements.templateForm?.addEventListener("submit", saveMessageTemplate);
  elements.templateList?.addEventListener("click", handleTemplateAction);
  elements.sendReplyButton.addEventListener("click", () => {
    sendReply().catch((error) => {
      showToast(translateErrorMessage(error.message), true);
    });
  });
  elements.replyContent?.addEventListener("keydown", handleReplyComposerKeydown);
  elements.invitationForm.addEventListener("submit", createInvitation);
  elements.userList.addEventListener("click", handleUserListAction);

  [
    elements.statusFilter,
    elements.urgencyFilter,
    elements.roleFilter,
    elements.responseFilter,
  ].forEach((select) => select.addEventListener("change", applyFilters));
}

// activa el botón "ver/ocultar contraseña" de los formularios.
function wirePasswordToggles() {
  document.querySelectorAll("[data-password-toggle]").forEach((button) => {
    button.addEventListener("click", () => togglePasswordVisibility(button));
  });
}

// carga selects que siempre usan listas fijas.
function populateFixedSelects() {
  populateSelect(elements.statusFilter, [""]);
  populateSelect(elements.urgencyFilter, [""]);
  populateRoleFilter();
  populateSelect(elements.quoteForm.elements.status, enums.status);
  populateSelect(elements.quoteForm.elements.urgency, enums.urgency);
  populateSelect(
    elements.quoteForm.elements.classification,
    enums.classification,
  );
  populateSelect(elements.quoteForm.elements.priority, enums.priority);
}

// el filtro de rol se adapta al perfil del usuario logueado.
// un junior no necesita filtrar por roles porque solo ve lo suyo.
function populateRoleFilter() {
  if (!elements.roleFilter) {
    return;
  }

  const role = state.session?.user?.role;
  if (!role) {
    elements.roleFilterGroup?.classList.add("hidden");
    elements.roleFilter.innerHTML = '<option value="">Todos</option>';
    elements.roleFilter.disabled = true;
    elements.roleFilter.value = "";
    return;
  }

  if (role === "JUNIOR") {
    elements.roleFilterGroup?.classList.add("hidden");
    elements.roleFilter.innerHTML = '<option value="">Todos</option>';
    elements.roleFilter.disabled = true;
    elements.roleFilter.value = "";
    return;
  }

  elements.roleFilterGroup?.classList.remove("hidden");

  const allowed =
    role === "ADMIN" ? ["ADMIN", "SENIOR", "JUNIOR"] : ["SENIOR", "JUNIOR"];

  const options =
    allowed.length > 1
      ? [
          '<option value="">Todos</option>',
          ...allowed.map(
            (value) => `<option value="${value}">${beautify(value)}</option>`,
          ),
        ]
      : [`<option value="${allowed[0]}">${beautify(allowed[0])}</option>`];

  elements.roleFilter.innerHTML = options.join("");
  elements.roleFilter.disabled = false;
  elements.roleFilter.value = "";
}

function populateSelect(select, values) {
  if (!select) {
    return;
  }
  if (values[0] !== "") {
    select.innerHTML = values
      .map((value) => `<option value="${value}">${beautify(value)}</option>`)
      .join("");
    return;
  }

  const currentId = select.id;
  let options = ['<option value="">Todos</option>'];
  if (currentId === "statusFilter") {
    options = [
      '<option value="">Todos</option>',
      ...enums.status.map(
        (value) => `<option value="${value}">${beautify(value)}</option>`,
      ),
    ];
  } else if (currentId === "urgencyFilter") {
    options = [
      '<option value="">Todas</option>',
      ...enums.urgency.map(
        (value) => `<option value="${value}">${beautify(value)}</option>`,
      ),
    ];
  } else if (currentId === "roleFilter") {
    // el filtro de rol se arma en populaterolefilter()
    options = ['<option value="">Todos</option>'];
  }
  select.innerHTML = options.join("");
}

// pregunta al backend si hay sesión abierta y acomoda la ui a eso.
async function refreshSession() {
  setAuthLoading(true, "Verificando sesión...");
  try {
    const session = await api("/api/v1/auth/me", { allowAnonymous: true });
    state.session = session;
    if (!session.authenticated) {
      state.authMode = session.requiresBootstrap ? "register" : "login";
    }
    renderAuthState();
    if (session.authenticated) {
      populateRoleFilter();
      loadMessageTemplates();
      await loadDashboardData();
      setDetailTab("details");
      syncAutoRefresh();
    } else {
      stopAutoRefresh();
    }
  } catch (error) {
    showToast(error.message, true);
  } finally {
    setAuthLoading(false);
  }
}

// decide si se muestra login/registro o la app principal.
function renderAuthState() {
  const session = state.session;
  if (!session) {
    return;
  }

  if (!session.authenticated) {
    elements.authGate.classList.remove("hidden");
    elements.sellerApp.classList.add("hidden");
    elements.authStatus.textContent = "Necesitás iniciar sesión";
    elements.authTitle.textContent = "Bandeja de ventas";
    elements.authSubtitle.textContent =
      "Ingresá con tu usuario para ver y gestionar tus oportunidades.";
    clearAuthError();
    updateAuthModeUI();
    elements.loginSection.classList.toggle(
      "hidden",
      state.authMode !== "login",
    );
    elements.registerSection.classList.toggle(
      "hidden",
      state.authMode !== "register",
    );
    return;
  }

  elements.authGate.classList.add("hidden");
  elements.sellerApp.classList.remove("hidden");
  elements.authStatus.textContent = "";
  elements.currentUserName.textContent = session.user.fullName;
  elements.currentUserRole.textContent = beautify(session.user.role);
  populateRoleFilter();
  loadMessageTemplates();
  elements.adminSection.classList.toggle(
    "hidden",
    session.user.role !== "ADMIN",
  );
  syncMobilePane();
}

function updateAuthModeUI() {
  const loginActive = state.authMode === "login";
  elements.showLoginButton.classList.toggle("button-primary", loginActive);
  elements.showLoginButton.classList.toggle("button-secondary", !loginActive);
  elements.showRegisterButton.classList.toggle("button-primary", !loginActive);
  elements.showRegisterButton.classList.toggle("button-secondary", loginActive);
}

// trae todo lo necesario para pintar la dashboard.
async function loadDashboardData() {
  await Promise.all([loadLeads(), loadAssignees(), loadAdminData()]);
}

function syncAutoRefresh() {
  if (!state.session?.authenticated || document.hidden) {
    stopAutoRefresh();
    return;
  }
  if (state.autoRefreshTimer) {
    return;
  }
  state.autoRefreshTimer = window.setInterval(() => {
    refreshLeadFeed().catch((error) => {
      console.error("No se pudo refrescar la bandeja automáticamente", error);
    });
  }, AUTO_REFRESH_INTERVAL_MS);
}

function stopAutoRefresh() {
  if (!state.autoRefreshTimer) {
    return;
  }
  window.clearInterval(state.autoRefreshTimer);
  state.autoRefreshTimer = null;
}

async function refreshLeadFeed() {
  if (!state.session?.authenticated || document.hidden) {
    return;
  }
  await loadLeads();
}

function registerServiceWorker() {
  if (!("serviceWorker" in navigator)) {
    return;
  }
  window.addEventListener("load", () => {
    navigator.serviceWorker
      .register("/seller-panel/service-worker.js", { scope: "/seller-panel/" })
      .catch((error) => {
        console.warn("No se pudo registrar el service worker del panel", error);
      });
  });
}

// el panel tiene dos vistas internas:
// 1. detalle comercial
// 2. historial de chat
function setDetailTab(tab) {
  state.detailTab = tab;

  const showDetails = tab === "details";
  document
    .querySelectorAll(".detail-tab-details")
    .forEach((section) => section.classList.toggle("hidden", !showDetails));
  document
    .querySelectorAll(".detail-tab-chat")
    .forEach((section) => section.classList.toggle("hidden", showDetails));

  if (elements.detailsTabButton && elements.chatTabButton) {
    elements.detailsTabButton.classList.toggle("button-primary", showDetails);
    elements.detailsTabButton.classList.toggle(
      "button-secondary",
      !showDetails,
    );
    elements.chatTabButton.classList.toggle("button-primary", !showDetails);
    elements.chatTabButton.classList.toggle("button-secondary", showDetails);
  }

  renderAssignees();
  if (tab === "chat") {
    refreshLeadFeed().catch((error) => {
      console.error("No se pudo refrescar el chat al abrir la pestaña", error);
    });
  }
}

function isMobileViewport() {
  return window.matchMedia("(max-width: 980px)").matches;
}

function showLeadListPane() {
  state.mobilePane = "list";
  syncMobilePane();
}

function showLeadDetailPane() {
  state.mobilePane = "detail";
  syncMobilePane();
}

function syncMobilePane() {
  if (!elements.sellerApp) {
    return;
  }
  const showDetail = isMobileViewport() && state.mobilePane === "detail";
  elements.sellerApp.classList.toggle("mobile-pane-detail", showDetail);
  elements.sellerApp.classList.toggle("mobile-pane-list", !showDetail);
}

async function loadLeads() {
  const leads = await api("/api/v1/leads");
  state.leads = leads;
  if (!state.selectedLeadId && leads.length > 0) {
    state.selectedLeadId = leads[0].id;
  }
  applyFilters();
}

async function loadAdminData() {
  if (!isAdmin()) {
    state.users = [];
    state.invitations = [];
    renderAdminData();
    return;
  }

  const [users, invitations] = await Promise.all([
    api("/api/v1/admin/users"),
    api("/api/v1/admin/invitations"),
  ]);
  state.users = users;
  state.invitations = invitations;
  renderAdminData();
}

async function loadAssignees() {
  try {
    state.assignees = await api("/api/v1/users/assignees");
  } catch (error) {
    state.assignees = [];
  }
  renderAssignees();
}

function renderAssignees() {
  const canAssign = canAssignLeads();
  const shouldShow =
    canAssign && state.assignees.length > 0 && state.detailTab === "details";

  elements.assignmentSection?.classList.toggle("hidden", !shouldShow);

  if (!elements.assignUserSelect) {
    return;
  }

  elements.assignUserSelect.innerHTML = state.assignees
    .map(
      (user) =>
        `<option value="${user.id}">${escapeHtml(user.fullName)} · ${beautify(user.role)}</option>`,
    )
    .join("");
}

function renderAdminData() {
  elements.userList.innerHTML =
    state.users.length === 0
      ? `<div class="message-bubble"><p>Todavía no hay usuarios registrados.</p></div>`
      : state.users
          .map(
            (user) => `
            <article class="message-bubble user-entry">
                <div>
                    <strong>${escapeHtml(user.fullName)}</strong>
                    <p>${escapeHtml(user.email)}</p>
                    <p>${beautify(user.role)}</p>
                </div>
                ${
                  state.session?.user?.id === user.id
                    ? ""
                    : `
                    <button
                        class="user-remove"
                        type="button"
                        data-action="deactivate-user"
                        data-user-id="${escapeHtml(user.id)}"
                        title="Eliminar usuario"
                        aria-label="Eliminar usuario"
                    >×</button>
                `
                }
            </article>
        `,
          )
          .join("");

  const pendingInvitations = state.invitations
    .filter((invitation) => !invitation.used)
    .filter(
      (invitation) => new Date(invitation.expiresAt).getTime() > Date.now(),
    )
    .sort(
      (left, right) =>
        new Date(right.createdAt).getTime() -
        new Date(left.createdAt).getTime(),
    );

  elements.invitationList.innerHTML =
    pendingInvitations.length === 0
      ? `<div class="message-bubble"><p>No hay invitaciones pendientes por ahora.</p></div>`
      : pendingInvitations
          .map(
            (invitation) => `
            <div class="message-bubble">
                <strong>${escapeHtml(invitation.email)}</strong>
                <p>${beautify(invitation.role)} · Pendiente</p>
                <p>Vence ${formatDate(invitation.expiresAt)}</p>
            </div>
        `,
          )
          .join("");
}

async function handleUserListAction(event) {
  const button = event.target.closest("[data-action='deactivate-user']");
  if (!button) {
    return;
  }
  const userId = button.dataset.userId;
  if (!userId) {
    return;
  }
  if (
    !window.confirm(
      "¿Querés eliminar este usuario? Se va a borrar su cuenta y se van a liberar las oportunidades que tenga asignadas.",
    )
  ) {
    return;
  }
  try {
    await api(`/api/v1/admin/users/${userId}`, { method: "DELETE" });
    await loadDashboardData();
    showToast("Usuario eliminado.");
  } catch (error) {
    showToast(translateErrorMessage(error.message), true);
  }
}

// recalcula la lista visible según filtros y vuelve a pintar lista y detalle.
function applyFilters() {
  const status = elements.statusFilter.value;
  const urgency = elements.urgencyFilter.value;
  const role = elements.roleFilter.value;
  const responseFilter = elements.responseFilter.value;

  state.filteredLeads = state.leads.filter((lead) => {
    const responseMatch =
      responseFilter === "" ||
      (responseFilter === "responded" && lead.responded) ||
      (responseFilter === "pending" && !lead.responded);

    return (
      (!status || lead.status === status) &&
      (!urgency || lead.urgency === urgency) &&
      (!role || lead.sellerRole === role) &&
      responseMatch
    );
  });

  if (
    state.filteredLeads.length > 0 &&
    !state.filteredLeads.some((lead) => lead.id === state.selectedLeadId)
  ) {
    state.selectedLeadId = state.filteredLeads[0].id;
  }

  renderLeadList();
  renderSelectedLead();
}

// pinta la columna izquierda de oportunidades.
function renderLeadList() {
  elements.leadCount.textContent = `${state.filteredLeads.length} oportunidades`;

  if (state.filteredLeads.length === 0) {
    elements.conversationList.innerHTML = `
            <div class="empty-state">
                <div>
                    <h2>Sin resultados</h2>
                    <p>Probá con otros filtros o esperá nuevas oportunidades.</p>
                </div>
            </div>
        `;
    return;
  }

  elements.conversationList.innerHTML = state.filteredLeads
    .map(
      (lead) => `
        <article class="conversation-card role-${lead.sellerRole.toLowerCase()} urgency-${lead.urgency.toLowerCase()} ${lead.id === state.selectedLeadId ? "active" : ""}" data-lead-id="${lead.id}">
            <div class="lead-topline">
                <h3>${escapeHtml(lead.customerName || "Contacto sin nombre")}</h3>
                <span>${formatCurrency(lead.currency, lead.total)}</span>
            </div>
            <p>${escapeHtml(lead.productName || "Producto a definir")}</p>
            ${renderLeadCardSignals(lead)}
            <div class="conversation-meta">
                <span>Chat ${lead.chatwootConversationId}</span>
                <span>${escapeHtml(lead.assignedToUserName || "Bandeja compartida")}</span>
            </div>
        </article>
    `,
    )
    .join("");

  document.querySelectorAll(".conversation-card").forEach((card) => {
    card.addEventListener("click", () => {
      state.selectedLeadId = card.dataset.leadId;
      renderLeadList();
      renderSelectedLead();
      showLeadDetailPane();
    });
  });
}

// pinta la columna derecha con el detalle de la oportunidad elegida.
function renderSelectedLead() {
  const lead = getSelectedLead();
  if (!lead) {
    elements.detailEmpty.classList.remove("hidden");
    elements.detailContent.classList.add("hidden");
    state.lastRenderedLeadId = null;
    state.lastRenderedMessageCount = 0;
    syncMobilePane();
    return;
  }

  const switchedLead = state.lastRenderedLeadId !== lead.id;
  const messageCount = Array.isArray(lead.rawMessages) ? lead.rawMessages.length : 0;
  const shouldScrollMessages = switchedLead || messageCount !== state.lastRenderedMessageCount;

  elements.detailEmpty.classList.add("hidden");
  elements.detailContent.classList.remove("hidden");

  elements.detailTitle.textContent = `${lead.customerName} · ${lead.productName}`;
  elements.detailFlags.innerHTML = renderLeadDetailSignals(lead);
  renderChatHeader(lead);
  renderChatDiagnostic(lead);

  renderWebQuoteDetails(lead.webQuoteDetails, lead.currency);

  elements.deleteLeadButton?.classList.toggle("hidden", !isAdmin());
  elements.claimLeadButton.classList.toggle("hidden", !canClaim(lead));
  elements.releaseLeadButton.classList.toggle("hidden", !canRelease(lead));
  renderAssignees();
  renderMessageTemplates();
  updateReplyComposerState(lead);

  populateForm(lead, { resetReply: switchedLead });
  renderMessages(lead.rawMessages || [], { scrollToBottom: shouldScrollMessages }, lead);
  state.lastRenderedLeadId = lead.id;
  state.lastRenderedMessageCount = messageCount;
  syncMobilePane();
}

// completa el formulario de presupuesto con el lead actual.
function populateForm(lead, options = {}) {
  const derived = derivePdfEditableFields(lead);
  const form = elements.quoteForm;
  form.elements.productName.value = derived.productName;
  form.elements.projectType.value = derived.projectType;
  form.elements.location.value = derived.location;
  form.elements.squareMeters.value = derived.squareMeters ?? "";
  form.elements.freight.value = derived.freight ?? 0;
  form.elements.currency.value = derived.currency;
  form.elements.discount.value = lead.discount ?? 0;
  form.elements.notes.value = derived.notes;

  elements.itemsContainer.innerHTML = "";
  const items =
    Array.isArray(lead.items) && lead.items.length > 0
      ? lead.items
      : [
          {
            description: derived.productName || "Producto a cotizar",
            quantity: 1,
            unitPrice: lead.total ?? 0,
          },
        ];
  items.forEach((item) => addItemRow(item));
  if (options.resetReply) {
    elements.replyContent.value = "";
  }
}

// cada renglón representa un ítem comercial de la cotización.
function addItemRow(item = { description: "", quantity: 1, unitPrice: 0 }) {
  const row = document.createElement("div");
  row.className = "item-row";
  row.innerHTML = `
        <label>Descripción
            <input class="item-description" value="${escapeAttribute(item.description)}" required>
        </label>
        <label>Cantidad
            <input class="item-quantity" type="number" min="1" value="${item.quantity}">
        </label>
        <label>Precio unitario
            <input class="item-unit-price" type="number" min="0" step="0.01" value="${item.unitPrice}">
        </label>
        <button class="button button-secondary" type="button">Quitar</button>
    `;
  row.querySelector("button").addEventListener("click", () => row.remove());
  elements.itemsContainer.appendChild(row);
}

// dibuja el historial de conversación con burbujas de ida y vuelta.
function renderMessages(messages, options = {}, lead = null) {
  if (messages.length === 0) {
    elements.messagesList.innerHTML = `<div class="chat-empty-state"><p>Todavía no hay mensajes para mostrar.</p></div>`;
    return;
  }
  elements.messagesList.innerHTML = messages
    .map(
      (message, index) => `
        <div class="chat-message-row chat-message-row-${getMessageDirection(message, index)}">
            <div class="chat-bubble chat-bubble-${getMessageDirection(message, index)}">
                ${renderMessageContent(message, lead)}
            </div>
        </div>
    `,
    )
    .join("");
  if (options.scrollToBottom) {
    elements.messagesList.scrollTop = elements.messagesList.scrollHeight;
  }
}

function renderMessageContent(message, lead) {
  const pdfMessage = parsePdfMessage(message);
  if (!pdfMessage) {
    return `<p>${escapeHtml(stripMessagePrefix(message))}</p>`;
  }

  const href = lead ? `/api/v1/leads/${lead.id}/pdf` : "#";
  return `
    <a class="chat-file-card" href="${href}" target="_blank" rel="noopener noreferrer">
      <div class="chat-file-icon" aria-hidden="true">PDF</div>
      <div class="chat-file-copy">
        <strong>${escapeHtml(pdfMessage.fileName)}</strong>
        <p>${escapeHtml(pdfMessage.caption)}</p>
      </div>
    </a>
  `;
}

function parsePdfMessage(message) {
  const raw = String(message || "");
  const match = raw.match(/\[PDF\|([^|\]]+)\|([\s\S]+)\]$/);
  if (!match) {
    return null;
  }
  return {
    fileName: match[1].trim(),
    caption: match[2].trim(),
  };
}

function renderChatHeader(lead) {
  if (elements.chatContactName) {
    elements.chatContactName.textContent = lead.customerName || "Contacto";
  }
  if (elements.chatContactPhone) {
    elements.chatContactPhone.textContent =
      lead.customerPhone || "Sin teléfono";
  }
}

function renderChatDiagnostic(lead) {
  if (!elements.chatDiagnosticBox) {
    return;
  }
  elements.chatDiagnosticBox.classList.add("hidden");
  elements.chatDiagnosticBox.textContent = "";
}

// a veces el lead trae datos mezclados.
// esta función arma una versión más limpia para editar.
function derivePdfEditableFields(lead) {
  const details = lead.webQuoteDetails || {};
  const tipoSolicitud = details.tipoSolicitud
    ? beautify(details.tipoSolicitud)
    : "";
  const aplicacion = details.aplicacion ? beautify(details.aplicacion) : "";
  const normalizedProjectType =
    lead.projectType && lead.projectType !== "Formulario web"
      ? lead.projectType
      : "";
  const normalizedProductName =
    lead.productName && lead.productName !== "Cotización web"
      ? lead.productName
      : "";
  const normalizedNotes = sanitizeCommercialNotes(lead.notes);

  return {
    productName:
      normalizedProductName ||
      [tipoSolicitud, aplicacion].filter(Boolean).join(" · ") ||
      "Producto a definir",
    projectType:
      normalizedProjectType ||
      (details.tipoProyecto ? beautify(details.tipoProyecto) : ""),
    location:
      lead.location ||
      (details.departamento ? beautify(details.departamento) : ""),
    squareMeters:
      lead.squareMeters ??
      details.metrosCuadradosConMerma ??
      details.metrosCuadrados ??
      "",
    freight: lead.freight ?? 0,
    currency: lead.currency || details.moneda || "USD",
    notes:
      normalizedNotes ||
      [
        details.instalacion
          ? `Instalación: ${beautify(details.instalacion)}`
          : "",
        details.accesoLogistico
          ? `Acceso logístico: ${beautify(details.accesoLogistico)}`
          : "",
        details.alturaMontaje
          ? `Altura de montaje: ${beautify(details.alturaMontaje)}`
          : "",
      ]
        .filter(Boolean)
        .join(" · "),
  };
}

// evita que notas automáticas demasiado técnicas ensucien la edición.
function sanitizeCommercialNotes(value) {
  const text = String(value || "").trim();
  if (!text) {
    return "";
  }

  const withoutDiagnostics = text
    .replace(
      /\n*\s*Diagnóstico(?: envío(?: PDF)?(?: Chatwoot| Twilio WhatsApp)?|(?: Chatwoot| Twilio WhatsApp)):[\s\S]*$/i,
      "",
    )
    .trim();

  if (
    /solicitud desde formulario web/i.test(withoutDiagnostics) ||
    /detalle del formulario:/i.test(withoutDiagnostics)
  ) {
    return "";
  }

  return withoutDiagnostics;
}

async function login(event) {
  event.preventDefault();
  const payload = formJson(elements.loginForm, ["email", "password"]);
  clearAuthError();
  setAuthLoading(true, "Iniciando sesión...");
  try {
    const user = await api("/api/v1/auth/login", {
      method: "POST",
      body: payload,
    });
    state.session = { authenticated: true, requiresBootstrap: false, user };
    renderAuthState();
    await loadDashboardData();
    syncAutoRefresh();
    showToast("Sesión iniciada.");
  } catch (error) {
    showAuthError(error.message);
  } finally {
    setAuthLoading(false);
  }
}

async function register(event) {
  event.preventDefault();
  const payload = formJson(elements.registerForm, [
    "fullName",
    "email",
    "password",
  ]);
  clearAuthError();
  setAuthLoading(true, "Creando sesión...");
  try {
    const user = await api("/api/v1/auth/register", {
      method: "POST",
      body: payload,
    });
    state.session = { authenticated: true, requiresBootstrap: false, user };
    renderAuthState();
    await loadDashboardData();
    syncAutoRefresh();
    showToast("Usuario registrado con éxito.");
  } catch (error) {
    showAuthError(error.message);
  } finally {
    setAuthLoading(false);
  }
}

function setAuthLoading(isLoading, message = "Cargando...") {
  state.authLoading = isLoading;
  if (elements.authStatus) {
    elements.authStatus.textContent = isLoading
      ? message
      : "Necesitás iniciar sesión";
    elements.authStatus.classList.toggle("is-loading", isLoading);
  }

  [
    elements.showLoginButton,
    elements.showRegisterButton,
    elements.loginForm,
    elements.registerForm,
  ]
    .filter(Boolean)
    .forEach((node) => {
      node
        .querySelectorAll("input, textarea, select, button")
        .forEach((control) => {
          control.disabled = isLoading;
        });
    });
}

async function logout() {
  await api("/api/v1/auth/logout", { method: "POST" });
  stopAutoRefresh();
  state.session = {
    authenticated: false,
    requiresBootstrap: false,
    user: null,
  };
  state.leads = [];
  state.filteredLeads = [];
  state.messageTemplates = [];
  state.templateUnlockedLeadIds = [];
  state.selectedLeadId = null;
  state.mobilePane = "list";
  state.lastRenderedLeadId = null;
  state.lastRenderedMessageCount = 0;
  state.authMode = "login";
  renderAuthState();
}

async function deleteOwnAccount() {
  if (
    !window.confirm(
      "¿Querés eliminar tu cuenta? Se va a cerrar tu sesión y después no vas a poder volver a entrar con este usuario.",
    )
  ) {
    return;
  }

  try {
    await api("/api/v1/auth/account", { method: "DELETE" });
    state.session = {
      authenticated: false,
      requiresBootstrap: false,
      user: null,
    };
    state.leads = [];
    state.filteredLeads = [];
    state.selectedLeadId = null;
    state.users = [];
    state.invitations = [];
    state.assignees = [];
    state.messageTemplates = [];
    state.templateUnlockedLeadIds = [];
    state.mobilePane = "list";
    state.lastRenderedLeadId = null;
    state.lastRenderedMessageCount = 0;
    state.authMode = "login";
    stopAutoRefresh();
    renderAuthState();
    showToast("Tu cuenta fue eliminada.");
  } catch (error) {
    showToast(translateErrorMessage(error.message), true);
  }
}

async function createInvitation(event) {
  event.preventDefault();
  const payload = formJson(elements.invitationForm, ["email", "role"]);
  await api("/api/v1/admin/invitations", { method: "POST", body: payload });
  elements.invitationForm.reset();
  await loadAdminData();
  showToast("Invitación enviada.");
}

// toma lo del formulario y lo manda al backend como actualización de la cotización.
async function saveQuote() {
  const lead = getSelectedLead();
  if (!lead) return;
  const payload = {
    customerName: lead.customerName,
    customerPhone: lead.customerPhone,
    customerEmail: lead.customerEmail,
    productName: elements.quoteForm.elements.productName.value,
    projectType: elements.quoteForm.elements.projectType.value,
    location: elements.quoteForm.elements.location.value,
    squareMeters: elements.quoteForm.elements.squareMeters.value
      ? Number(elements.quoteForm.elements.squareMeters.value)
      : null,
    freight: Number(elements.quoteForm.elements.freight.value || 0),
    notes: elements.quoteForm.elements.notes.value,
    currency: elements.quoteForm.elements.currency.value,
    discount: Number(elements.quoteForm.elements.discount.value || 0),
    status: lead.status,
    urgency: lead.urgency,
    classification: lead.classification,
    priority: lead.priority,
    items: [...elements.itemsContainer.querySelectorAll(".item-row")].map(
      (row) => ({
        description: row.querySelector(".item-description").value,
        quantity: Number(row.querySelector(".item-quantity").value),
        unitPrice: Number(row.querySelector(".item-unit-price").value),
      }),
    ),
  };
  const updatedLead = await api(`/api/v1/leads/${lead.id}/quote`, {
    method: "PUT",
    body: payload,
  });
  mergeLead(updatedLead);
  showToast("Presupuesto actualizado.");
}

function openPdf() {
  const lead = getSelectedLead();
  if (!lead) return;

  // abrimos el endpoint directo para que el navegador maneje el pdf.
  // en algunos mobile browsers window.open() puede devolver null aunque abra la pestaña,
  // lo que puede terminar causando dobles navegaciones si hacemos fallback.
  const url = `/api/v1/leads/${lead.id}/pdf`;

  const link = document.createElement("a");
  link.href = url;
  link.target = "_blank";
  link.rel = "noopener noreferrer";
  link.style.display = "none";
  document.body.appendChild(link);
  link.click();
  link.remove();
}

async function sendPdfToChat() {
  const lead = getSelectedLead();
  if (!lead) return;

  const updatedLead = await api(`/api/v1/leads/${lead.id}/pdf/send-to-chat`, {
    method: "POST",
  });
  mergeLead(updatedLead);
  showToast("PDF enviado al chat.");
}

async function claimLead() {
  const lead = getSelectedLead();
  if (!lead) return;
  const updatedLead = await api(`/api/v1/leads/${lead.id}/claim`, {
    method: "POST",
  });
  mergeLead(updatedLead);
  showToast("Chat tomado.");
}

async function releaseLead() {
  const lead = getSelectedLead();
  if (!lead) return;
  const updatedLead = await api(`/api/v1/leads/${lead.id}/release`, {
    method: "POST",
  });
  mergeLead(updatedLead);
  showToast("Chat liberado.");
}

async function assignLead() {
  const lead = getSelectedLead();
  if (!lead || !elements.assignUserSelect.value) return;
  const updatedLead = await api(`/api/v1/leads/${lead.id}/assign`, {
    method: "POST",
    body: { assigneeUserId: elements.assignUserSelect.value },
  });
  mergeLead(updatedLead);
  showToast("Chat asignado.");
}

async function deleteLead() {
  const lead = getSelectedLead();
  if (!lead) {
    return;
  }
  if (!isAdmin()) {
    showToast("Solo un administrador puede eliminar oportunidades.", true);
    return;
  }

  const confirmed = window.confirm(
    "¿Querés eliminar esta oportunidad? Esta acción no se puede deshacer.",
  );
  if (!confirmed) {
    return;
  }

  await api(`/api/v1/leads/${lead.id}`, { method: "DELETE" });
  state.leads = state.leads.filter((item) => item.id !== lead.id);
  state.filteredLeads = state.filteredLeads.filter(
    (item) => item.id !== lead.id,
  );
  state.selectedLeadId = state.leads.length > 0 ? state.leads[0].id : null;
  applyFilters();
  showToast("Oportunidad eliminada.");
}

async function sendReply() {
  const lead = getSelectedLead();
  const content = elements.replyContent.value.trim();
  if (!lead || !content) return;
  if (isReplyLocked(lead)) {
    showToast("La primera respuesta tiene que salir de una plantilla.", true);
    return;
  }
  const updatedLead = await api(`/api/v1/leads/${lead.id}/reply`, {
    method: "POST",
    body: { content },
  });
  mergeLead(updatedLead);
  elements.replyContent.value = "";
  showToast("Respuesta enviada.");
}

function handleReplyComposerKeydown(event) {
  if (event.key !== "Enter" || event.shiftKey) {
    return;
  }
  event.preventDefault();
  sendReply().catch((error) => {
    showToast(translateErrorMessage(error.message), true);
  });
}

// inserta o reemplaza un lead en memoria sin recargar la página.
function mergeLead(lead) {
  const index = state.leads.findIndex((item) => item.id === lead.id);
  if (index >= 0) {
    state.leads.splice(index, 1, lead);
  } else {
    state.leads.unshift(lead);
  }
  state.selectedLeadId = lead.id;
  applyFilters();
}

function getSelectedLead() {
  return state.leads.find((lead) => lead.id === state.selectedLeadId);
}

// reglas visuales y funcionales del panel según el rol.
function canClaim(lead) {
  const role = state.session?.user?.role;
  return !!lead && !lead.assignedToUserId && role === "SENIOR";
}

function canRelease(lead) {
  const user = state.session?.user;
  if (!user || !lead?.assignedToUserId) {
    return false;
  }
  return user.role === "ADMIN" || lead.assignedToUserId === user.id;
}

function isAdmin() {
  return state.session?.user?.role === "ADMIN";
}

function canAssignLeads() {
  const role = state.session?.user?.role;
  return role === "ADMIN" || role === "SENIOR";
}

// tarjeta grande de señales en el detalle del lead.
function renderLeadDetailSignals(lead) {
  const owner = lead.assignedToUserName || "Bandeja compartida";
  return `
    <div class="detail-signal-board role-${lead.sellerRole.toLowerCase()} urgency-${lead.urgency.toLowerCase()}">
      <div class="detail-signal-hero">
        <span class="detail-signal-kicker">${urgencyLabel(lead.urgency)}</span>
        <strong>${owner}</strong>
        <p>${beautify(lead.sellerRole)} · ${lead.responded ? "Conversación respondida" : "Pendiente de respuesta"}</p>
      </div>
      <div class="detail-signal-grid">
        <div class="detail-signal-pill">
          <span>Estado</span>
          <strong>${beautify(lead.status)}</strong>
        </div>
        <div class="detail-signal-pill">
          <span>Prioridad</span>
          <strong>${beautify(lead.priority)}</strong>
        </div>
        <div class="detail-signal-pill">
          <span>Respuesta</span>
          <strong>${lead.responded ? "Respondido" : "Pendiente"}</strong>
        </div>
      </div>
    </div>
  `;
}

// chips resumidos que se muestran en la lista lateral.
function renderLeadCardSignals(lead) {
  return `
    <div class="lead-signal-strip">
      <div class="lead-urgency lead-urgency-${lead.urgency.toLowerCase()}">
        <span class="lead-urgency-dot"></span>
        <span>${urgencyLabel(lead.urgency)}</span>
      </div>
      ${renderChip(lead.status, `status-${lead.status.toLowerCase()}`, "secondary")}
      <span class="lead-response-note lead-response-${lead.responded ? "responded" : "pending"}">
        ${lead.responded ? "Respondido" : "Pendiente"}
      </span>
    </div>
  `;
}

function renderChip(label, modifier, tone = "meta") {
  return `<span class="chip chip-${tone} chip-${modifier}">${escapeHtml(beautify(label))}</span>`;
}

function urgencyLabel(urgency) {
  return (
    {
      CRITICAL: "Atención crítica",
      HIGH: "Atención alta",
      MEDIUM: "Seguimiento activo",
      LOW: "Seguimiento sereno",
    }[urgency] || beautify(urgency)
  );
}

function isReplyLocked(lead) {
  if (!lead || lead.responded) {
    return false;
  }
  return !state.templateUnlockedLeadIds.includes(lead.id);
}

// la primera respuesta conviene que salga de una plantilla, así el arranque comercial queda parejo.
function updateReplyComposerState(lead) {
  if (!elements.replyContent || !elements.sendReplyButton) {
    return;
  }

  const locked = isReplyLocked(lead);
  elements.replyContent.disabled = locked;
  elements.sendReplyButton.disabled = locked;
  elements.replyContent.placeholder = locked
    ? "Elegí una plantilla para iniciar la conversación"
    : "Escribí una respuesta para enviar al cliente";
}

function templateStorageKey() {
  const userId = state.session?.user?.id;
  return userId ? `seller-panel.templates.${userId}` : null;
}

function loadMessageTemplates() {
  const key = templateStorageKey();
  if (!key) {
    state.messageTemplates = [];
    renderMessageTemplates();
    return;
  }

  try {
    state.messageTemplates = JSON.parse(
      window.localStorage.getItem(key) || "[]",
    );
  } catch (error) {
    state.messageTemplates = [];
  }
  renderMessageTemplates();
}

function persistMessageTemplates() {
  const key = templateStorageKey();
  if (!key) {
    return;
  }
  window.localStorage.setItem(key, JSON.stringify(state.messageTemplates));
}

// muestra las plantillas guardadas por el usuario en `localstorage`.
function renderMessageTemplates() {
  if (!elements.templateList) {
    return;
  }

  const templates = [
    ...buildDefaultMessageTemplates(getSelectedLead()),
    ...state.messageTemplates,
  ];

  elements.templateList.innerHTML =
    templates.length === 0
      ? '<div class="chat-empty-state compact"><p>Todavía no guardaste ninguna plantilla.</p></div>'
      : templates
          .map(
            (template) => `
              <article class="template-card ${template.builtIn ? "template-card-default" : ""}">
                <div>
                  <strong>${escapeHtml(template.name)}</strong>
                  ${template.builtIn ? '<span class="template-badge">Default</span>' : ""}
                  <p>${escapeHtml(template.body)}</p>
                </div>
                <div class="template-actions">
                  <button class="button button-ghost" type="button" data-action="use-template" data-template-id="${escapeHtml(template.id)}">Usar</button>
                  ${template.builtIn ? "" : `<button class="button button-ghost" type="button" data-action="delete-template" data-template-id="${escapeHtml(template.id)}">Borrar</button>`}
                </div>
              </article>
            `,
          )
          .join("");
}

function buildDefaultMessageTemplates(lead) {
  const customerName = lead?.customerName || "buen día";
  const productName = lead?.productName || "la propuesta";

  return [
    {
      id: "default-greeting",
      builtIn: true,
      name: "Saludo inicial",
      body: `Hola ${customerName}, gracias por escribirnos a Isopanel. Ya recibimos tu solicitud y estoy revisando la información para ayudarte con ${productName}.`,
    },
    {
      id: "default-pdf-followup",
      builtIn: true,
      name: "Envío de propuesta",
      body: `Hola ${customerName}, te comparto la propuesta de ${productName}. Si querés, revisamos juntos medidas, instalación y cualquier ajuste para dejarla alineada a tu proyecto.`,
    },
  ];
}

function saveMessageTemplate(event) {
  event.preventDefault();
  const name = elements.templateName?.value.trim();
  const body = elements.templateBody?.value.trim();
  if (!name || !body) {
    showToast(
      "Completá el nombre y el mensaje para guardar la plantilla.",
      true,
    );
    return;
  }

  state.messageTemplates.unshift({
    id: `${Date.now()}`,
    name,
    body,
  });
  persistMessageTemplates();
  renderMessageTemplates();
  elements.templateForm?.reset();
  showToast("Plantilla guardada.");
}

function handleTemplateAction(event) {
  const button = event.target.closest("[data-action]");
  if (!button) {
    return;
  }

  if (button.dataset.action === "use-template") {
    const templateId = button.dataset.templateId;
    const template = [
      ...buildDefaultMessageTemplates(getSelectedLead()),
      ...state.messageTemplates,
    ].find((item) => item.id === templateId);
    if (!template) {
      return;
    }
    const lead = getSelectedLead();
    if (lead && !state.templateUnlockedLeadIds.includes(lead.id)) {
      state.templateUnlockedLeadIds.push(lead.id);
    }
    elements.replyContent.value = template.body;
    updateReplyComposerState(lead);
    elements.replyContent.focus();
    showToast("Plantilla cargada.");
    return;
  }

  if (button.dataset.action === "delete-template") {
    const templateId = button.dataset.templateId;
    state.messageTemplates = state.messageTemplates.filter(
      (item) => item.id !== templateId,
    );
    persistMessageTemplates();
    renderMessageTemplates();
    showToast("Plantilla eliminada.");
  }
}

// intenta deducir si un mensaje va del lado cliente o del lado asesor.
function getMessageDirection(message, index) {
  if (/^asesor\b|^vendedor\b|^agente\b/i.test(message)) {
    return "outgoing";
  }
  if (/^cliente\b|^contacto\b/i.test(message)) {
    return "incoming";
  }
  return index % 2 === 0 ? "incoming" : "outgoing";
}

function stripMessagePrefix(message) {
  return String(message || "").replace(
    /^(cliente|contacto|asesor|vendedor|agente)\s*[^:]*:\s*/i,
    "",
  );
}

function formJson(form, fields) {
  const data = Object.fromEntries(new FormData(form).entries());
  return fields.reduce((accumulator, key) => {
    accumulator[key] = data[key];
    return accumulator;
  }, {});
}

// cliente http mínimo del panel.
// centraliza `fetch`, json y manejo básico de errores o sesión.
async function api(url, options = {}) {
  const response = await fetch(url, {
    method: options.method || "GET",
    headers: {
      "Content-Type": "application/json",
      ...(options.headers || {}),
    },
    body: options.body ? JSON.stringify(options.body) : undefined,
  });

  if (!response.ok) {
    if (options.allowAnonymous && response.status === 401) {
      return { authenticated: false, requiresBootstrap: false, user: null };
    }
    return handleHttpError(response);
  }

  if (response.status === 204) {
    return null;
  }
  return response.json();
}

async function handleHttpError(response) {
  if (response.status === 401) {
    state.session = {
      authenticated: false,
      requiresBootstrap: false,
      user: null,
    };
    renderAuthState();
    throw new Error("Tu sesión venció. Volvé a iniciar sesión.");
  }
  const body = await response.json().catch(() => ({}));
  const details = Array.isArray(body.details) ? body.details : [];
  const detailMessage = details
    .map((item) =>
      translateErrorMessage(
        `${item.field ? `${item.field}: ` : ""}${item.message || ""}`,
      ),
    )
    .filter(Boolean)
    .join("\n");
  const message = translateErrorMessage(
    body.error || "Ocurrió un problema inesperado.",
  );
  throw new Error(detailMessage ? `${message}\n${detailMessage}` : message);
}

function formatCurrency(currency, value) {
  const normalizedCurrency = normalizeCurrencyCode(currency);
  const numericValue = Number(value || 0);

  try {
    return new Intl.NumberFormat("es-UY", {
      style: "currency",
      currency: normalizedCurrency,
      maximumFractionDigits: 2,
    }).format(numericValue);
  } catch (error) {
    console.warn("No se pudo formatear la moneda del lead", {
      currency,
      normalizedCurrency,
      value,
      error,
    });
    return `${normalizedCurrency} ${formatNumber(numericValue)}`;
  }
}

function normalizeCurrencyCode(currency) {
  const raw = String(currency || "").trim();
  if (!raw) {
    return "USD";
  }

  const normalized = raw.toUpperCase();
  const aliases = {
    $: "USD",
    US$: "USD",
    U$S: "USD",
    USD$: "USD",
    UYU$: "UYU",
    $U: "UYU",
    ARS$: "ARS",
    AR$: "ARS",
    EUR$: "EUR",
  };

  if (aliases[normalized]) {
    return aliases[normalized];
  }

  if (/^[A-Z]{3}$/.test(normalized)) {
    return normalized;
  }

  return "USD";
}

function formatDate(value) {
  return new Intl.DateTimeFormat("es-UY", {
    dateStyle: "medium",
    timeStyle: "short",
  }).format(new Date(value));
}

function beautify(value) {
  const raw = String(value || "");
  if (!raw) {
    return "";
  }

  const normalized = raw.toUpperCase();
  if (translations[normalized]) {
    return translations[normalized];
  }

  return raw
    .toLowerCase()
    .replaceAll(/[_-]/g, " ")
    .replace(/\b\w/g, (match) => match.toUpperCase());
}

function renderWebQuoteDetails(details, currency) {
  const hasDetails = !!details;

  elements.webQuoteDetailsSection?.classList.toggle("hidden", !hasDetails);

  if (!hasDetails) {
    if (elements.webQuoteDetailsList) {
      elements.webQuoteDetailsList.innerHTML = "";
    }
    return;
  }

  const fields = [
    ["Tipo de solicitud", beautify(details.tipoSolicitud)],
    ["Acción", beautify(details.accion)],
    ["Moneda", details.moneda || currency || "USD"],
    ["Tipo de proyecto", beautify(details.tipoProyecto)],
    ["Aplicación", beautify(details.aplicacion)],
    ["Núcleo", beautify(details.nucleo)],
    ["Espesor", details.espesorMm == null ? null : `${details.espesorMm} mm`],
    ["Terminación interior", beautify(details.terminacionInterior)],
    ["Departamento", beautify(details.departamento)],
    [
      "Distancia estimada",
      details.distanciaEstimadaKm == null
        ? null
        : `${formatNumber(details.distanciaEstimadaKm)} km`,
    ],
    ["Acceso logístico", beautify(details.accesoLogistico)],
    ["Urgencia", beautify(details.urgencia)],
    ["Instalación", beautify(details.instalacion)],
    ["Altura de montaje", beautify(details.alturaMontaje)],
    [
      "Medidas",
      details.largo != null && details.ancho != null
        ? `${formatNumber(details.largo)} x ${formatNumber(details.ancho)}`
        : null,
    ],
    [
      "Metros cuadrados",
      details.metrosCuadrados == null
        ? null
        : formatNumber(details.metrosCuadrados),
    ],
    [
      "Metros cuadrados (con merma)",
      details.metrosCuadradosConMerma == null
        ? null
        : formatNumber(details.metrosCuadradosConMerma),
    ],
    [
      "Paneles (referencia)",
      details.panelesCantidadReferencia == null
        ? null
        : String(details.panelesCantidadReferencia),
    ],
    [
      "Precio material base",
      details.precioMaterialBaseM2Usd == null
        ? null
        : `${formatCurrency(details.moneda || currency || "USD", details.precioMaterialBaseM2Usd)} / m²`,
    ],
  ].filter((item) => item[1] != null && String(item[1]).trim() !== "");

  if (elements.webQuoteDetailsList) {
    elements.webQuoteDetailsList.innerHTML = fields
      .map(
        ([label, value]) =>
          `<div><dt>${escapeHtml(label)}</dt><dd>${escapeHtml(value)}</dd></div>`,
      )
      .join("");
  }
}

function formatNumber(value) {
  if (value == null) {
    return "-";
  }
  return new Intl.NumberFormat("es-UY", {
    maximumFractionDigits: 2,
  }).format(Number(value));
}

// toast simple para feedback visual de acciones exitosas o fallidas.
function showToast(message, isError = false) {
  elements.toast.textContent = message;
  elements.toast.style.background = isError
    ? "rgba(143, 45, 45, 0.96)"
    : "rgba(10, 58, 106, 0.94)";
  elements.toast.classList.remove("hidden");
  clearTimeout(showToast.timeoutId);
  showToast.timeoutId = setTimeout(
    () => elements.toast.classList.add("hidden"),
    3000,
  );
}

function showAuthError(message) {
  if (!elements.authError) {
    showToast(message, true);
    return;
  }
  const lines = String(message || "")
    .split("\n")
    .filter(Boolean);
  const translatedLines = lines.map((line) => translateErrorMessage(line));
  elements.authError.innerHTML = translatedLines
    .map((line) => escapeHtml(line))
    .join("<br>");
  elements.authError.classList.remove("hidden");
  showToast(
    translatedLines[0] || "No pudimos completar la acción en este momento.",
    true,
  );
}

function clearAuthError() {
  if (!elements.authError) {
    return;
  }
  elements.authError.innerHTML = "";
  elements.authError.classList.add("hidden");
}

function togglePasswordVisibility(button) {
  const wrapper = button.closest(".password-field");
  if (!wrapper) {
    return;
  }
  const input = wrapper.querySelector("input");
  if (!input) {
    return;
  }
  const isHidden = input.type === "password";
  input.type = isHidden ? "text" : "password";
  button.classList.toggle("is-visible", isHidden);
  button.setAttribute(
    "aria-label",
    isHidden ? "Ocultar contraseña" : "Mostrar contraseña",
  );
  button.setAttribute("aria-pressed", String(isHidden));
}

// traduce errores técnicos del backend a mensajes más humanos para el vendedor.
function translateErrorMessage(message) {
  const normalized = String(message || "").toLowerCase();

  if (
    normalized.includes("bad credentials") ||
    normalized.includes("invalid credentials") ||
    normalized.includes("user not found after login")
  ) {
    return "Correo o contraseña incorrectos.";
  }
  if (normalized.includes("user already exists")) {
    return "Ese correo ya está registrado.";
  }
  if (normalized.includes("email is not authorized by an admin")) {
    return "Ese correo todavía no fue habilitado por un administrador.";
  }
  if (normalized.includes("invitation already used")) {
    return "Esa invitación ya fue utilizada.";
  }
  if (normalized.includes("invitation expired")) {
    return "La invitación para ese correo ya venció.";
  }
  if (
    normalized.includes(
      "no podés eliminar la última cuenta admin mientras existan otros usuarios activos",
    )
  ) {
    return "No podés eliminar la última cuenta de administrador mientras haya otros usuarios activos.";
  }
  if (normalized.includes("password must have at least 8 characters")) {
    return "La contraseña debe tener al menos 8 caracteres.";
  }
  if (
    normalized.includes("password must not be blank") ||
    normalized.includes("password is required")
  ) {
    return "La contraseña es obligatoria.";
  }
  if (normalized.includes("email is required")) {
    return "El correo es obligatorio.";
  }
  if (normalized.includes("must be a well-formed email address")) {
    return "El correo debe ser válido.";
  }
  if (normalized.includes("email must be a well-formed email address")) {
    return "El correo debe ser válido.";
  }
  if (normalized.includes("full name is required")) {
    return "El nombre completo es obligatorio.";
  }
  if (normalized.includes("full name must not be blank")) {
    return "El nombre completo es obligatorio.";
  }
  if (normalized.includes("a user with that email already exists")) {
    return "Ese correo ya tiene un usuario creado.";
  }
  if (normalized.includes("validation failed")) {
    return "Revisá los campos marcados.";
  }
  return message;
}

function openBlob(blob) {
  const url = URL.createObjectURL(blob);
  window.open(url, "_blank", "noopener,noreferrer");
  setTimeout(() => URL.revokeObjectURL(url), 15000);
}

function escapeHtml(value) {
  return String(value || "")
    .replaceAll("&", "&amp;")
    .replaceAll("<", "&lt;")
    .replaceAll(">", "&gt;")
    .replaceAll('"', "&quot;")
    .replaceAll("'", "&#39;");
}

function escapeAttribute(value) {
  return escapeHtml(value).replaceAll("`", "&#96;");
}
