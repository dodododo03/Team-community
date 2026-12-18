// 홈 화면: 서버에서 모임 목록/내 정보/커뮤니티 현황을 받아 화면을 그리고,
// 검색·카테고리·정렬·"모집 중만" 필터는 원본처럼 브라우저에서 즉시 적용한다.

const app = {
  me: null,            // 로그인한 유저 (비로그인이면 null)
  posts: [],           // 서버에서 받은 전체 모임
  category: "ALL",
  query: "",
  sort: "추천순",
  openOnly: false,

  async reload() {
    const [posts, summary] = await Promise.all([
      api("GET", "/api/posts"),
      api("GET", "/api/community/summary"),
    ]);
    this.posts = posts;
    renderFeed();
    renderSummary(summary);
  },

  // 새로 만든 카드로 스크롤
  highlight(postId) {
    this.category = "ALL";
    this.query = "";
    document.getElementById("searchInput").value = "";
    renderCategories();
    renderFeed();
    document.getElementById(`post-${postId}`)?.scrollIntoView({ behavior: "smooth", block: "center" });
  },
};

// ===== 헤더 (로그인 상태에 따라 로그인 버튼 / 프로필) =====
function renderHeader() {
  const actions = document.getElementById("headerActions");
  actions.querySelector(".login-link, .profile-wrap")?.remove();

  if (!app.me) {
    actions.append(el("a", { class: "login-link", href: `/login?next=${encodeURIComponent("/")}` }, "로그인"));
    return;
  }

  const menu = el("div", { class: "profile-menu", hidden: true },
    el("strong", {}, `${app.me.username}님`),
    el("span", {}, [app.me.studentId, app.me.major].filter(Boolean).join(" · ")),
    el("hr"),
    el("button", { class: "menu-item", onClick: () => { menu.hidden = true; openMyActivity(app); } },
      iconEl("user-round", 15), "내 활동"),
    el("button", { class: "menu-item", onClick: logout }, iconEl("log-out", 15), "로그아웃"));

  const button = el("button", {
    class: "profile-button", "aria-label": "내 프로필", "aria-haspopup": "true",
    style: { backgroundColor: avatarColor(app.me.username) },
    onClick: (event) => { event.stopPropagation(); menu.hidden = !menu.hidden; },
  }, initial(app.me.username));

  document.addEventListener("click", (event) => {
    if (!menu.hidden && !menu.contains(event.target)) menu.hidden = true;
  });
  actions.append(el("div", { class: "profile-wrap" }, button, menu));
}

async function logout() {
  try {
    await api("POST", "/api/users/logout");
  } finally {
    location.href = "/";
  }
}

// ===== 카테고리 탭 =====
function renderCategories() {
  const row = document.getElementById("categoryRow");
  row.replaceChildren(...CATEGORIES.map((c) =>
    el("button", {
      class: `category-tab ${app.category === c.code ? "active" : ""}`,
      role: "tab", "aria-selected": String(app.category === c.code),
      onClick: () => { app.category = c.code; renderCategories(); renderFeed(); },
    }, iconEl(c.icon, 17), c.label)));
}

// ===== 목록 (필터 + 정렬) =====
function filteredPosts() {
  const q = app.query.toLowerCase().trim();
  const result = app.posts.filter((p) => {
    const matchesCategory = app.category === "ALL" || p.category === app.category;
    const text = `${p.title} ${p.content} ${p.place ?? ""} ${p.lectureName ?? ""} ${p.author}`.toLowerCase();
    const matchesQuery = !q || text.includes(q);
    const matchesOpen = !app.openOnly || !p.closed;
    return matchesCategory && matchesQuery && matchesOpen;
  });

  const byNewest = (a, b) => new Date(b.createdAt) - new Date(a.createdAt);
  if (app.sort === "새로 올라온 순") return result.sort(byNewest);
  if (app.sort === "마감 임박순") {
    // 마감일 가까운 순 → (같으면) 남은 자리 적은 순. 상시 모집은 그 뒤, 이미 마감된 모임은 맨 뒤
    const NO_DEADLINE = 1e15;
    const CLOSED = 2e15;
    const key = (p) => (p.closed ? CLOSED : p.deadline ? new Date(p.deadline).getTime() : NO_DEADLINE);
    return result.sort((a, b) => key(a) - key(b) || remainingSeats(a) - remainingSeats(b));
  }
  // 추천순: 모집 중인 모임 먼저, 그 안에서는 최신순
  return result.sort((a, b) => Number(a.closed) - Number(b.closed) || byNewest(a, b));
}

function renderFeed() {
  const posts = filteredPosts();
  document.getElementById("resultCount").textContent = posts.length;
  const list = document.getElementById("groupsList");

  if (posts.length === 0) {
    list.replaceChildren(el("div", { class: "empty-state" },
      iconEl("search", 25),
      el("h3", {}, app.posts.length === 0 ? "아직 올라온 모임이 없어요" : "아직 딱 맞는 모임이 없어요"),
      el("p", {}, "다른 키워드로 검색하거나, 첫 모임을 만들어보세요."),
      el("button", { class: "secondary-button", onClick: () => openPostForm(app) }, "새 모임 만들기", iconEl("plus", 16))));
    return;
  }

  list.replaceChildren(...posts.map((post) => {
    const card = groupCard(post, { onOpen: (id) => openDetail(app, id), onBookmark: toggleBookmark });
    card.id = `post-${post.id}`;
    return card;
  }));
}

// ===== 북마크 =====
async function toggleBookmark(post) {
  if (!app.me) {
    toast("로그인하면 관심 모임을 저장할 수 있어요.", { iconName: "bookmark" });
    return;
  }
  const saving = !post.bookmarked;
  try {
    await api(saving ? "PUT" : "DELETE", `/api/posts/${post.id}/bookmark`);
    post.bookmarked = saving;
    renderFeed();
    toast(saving ? "관심 모임에 저장했어요." : "저장을 취소했어요.", { iconName: saving ? "check" : "bookmark" });
  } catch (e) {
    toastError(e);
  }
}

// ===== 커뮤니티 현황 (배너, 히어로, 우측 레일) =====
function renderSummary(summary) {
  document.getElementById("postsToday").textContent = `${summary.postsToday}개`;
  document.getElementById("memberCount").textContent = `${summary.memberCount.toLocaleString()}명`;
  document.getElementById("postsThisWeek").textContent = summary.postsThisWeek;
  document.getElementById("applicationsThisWeek").textContent = summary.applicationsThisWeek;
  renderWeeklyPick(summary.weeklyPick, (id) => openDetail(app, id));
  renderActivities(summary.recentActivities, (id) => openDetail(app, id));
  renderTrustAvatars(summary.recentActivities.map((a) => a.userName));
}

// ===== 이벤트 연결 =====
function bindEvents() {
  document.querySelectorAll("[data-action=create]").forEach((button) =>
    button.addEventListener("click", () => openPostForm(app)));

  document.getElementById("navActivity").addEventListener("click", (event) => {
    event.preventDefault();
    openMyActivity(app);
  });

  const search = document.getElementById("searchInput");
  const clear = document.getElementById("clearSearch");
  search.addEventListener("input", () => {
    app.query = search.value;
    clear.hidden = !search.value;
    renderFeed();
  });
  clear.addEventListener("click", () => {
    search.value = "";
    app.query = "";
    clear.hidden = true;
    renderFeed();
  });

  document.getElementById("sortSelect").addEventListener("change", (event) => {
    app.sort = event.target.value;
    renderFeed();
  });

  const openOnly = document.getElementById("openOnlyButton");
  openOnly.addEventListener("click", () => {
    app.openOnly = !app.openOnly;
    openOnly.classList.toggle("active", app.openOnly);
    openOnly.setAttribute("aria-pressed", String(app.openOnly));
    renderFeed();
  });

  document.getElementById("viewAllButton").addEventListener("click", () => {
    app.category = "ALL";
    app.query = "";
    app.openOnly = false;
    search.value = "";
    clear.hidden = true;
    openOnly.classList.remove("active");
    renderCategories();
    renderFeed();
  });
}

// HTML 에 적어둔 <span data-icon="..."> 자리에 아이콘 넣기
function fillStaticIcons() {
  document.querySelectorAll("[data-icon]").forEach((span) =>
    span.replaceWith(iconEl(span.dataset.icon, Number(span.dataset.size ?? 18))));
}

// ===== 시작 =====
(async function init() {
  fillStaticIcons();
  renderCategories();
  bindEvents();
  try {
    app.me = await api("GET", "/api/users/me");
  } catch (e) {
    app.me = null; // 401 = 로그인하지 않음
  }
  renderHeader();
  try {
    await app.reload();
  } catch (e) {
    document.getElementById("groupsList").replaceChildren(
      el("div", { class: "loading-state" }, "모임을 불러오지 못했어요. 새로고침 해주세요."));
    toastError(e);
  }
})();
