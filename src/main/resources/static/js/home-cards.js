// 홈 화면의 카드, 인기 모임, 최근 활동 그리기 (원본 gatherly 의 GroupCard, AvatarStack 등을 옮김)

// 카테고리: 서버 코드값 ↔ 화면 이름/아이콘/색
const CATEGORIES = [
  { code: "ALL", label: "전체", icon: "compass" },
  { code: "TEAM_PROJECT", label: "팀플·조별과제", icon: "users-round", tone: "coral" },
  { code: "STUDY", label: "스터디", icon: "book-open", tone: "lavender" },
  { code: "HOBBY", label: "취미·친목", icon: "heart", tone: "mint" },
  { code: "PROJECT", label: "프로젝트", icon: "sparkles", tone: "ink" },
];

function toneOf(categoryCode) {
  return CATEGORIES.find((c) => c.code === categoryCode)?.tone ?? "coral";
}

// 올라온 지 하루가 안 된 글
function isNewPost(post) {
  return post.createdAt && Date.now() - new Date(post.createdAt).getTime() < 24 * 60 * 60 * 1000;
}

function remainingSeats(post) {
  return post.maxMembers - post.joinedCount;
}

const STATUS_TEXT = { PENDING: "지원 완료 · 대기 중", ACCEPTED: "참여 확정", REJECTED: "아쉽게도 거절됨" };

function myStatusBadge(status) {
  if (!status) return null;
  const cls = { PENDING: "pending", ACCEPTED: "", REJECTED: "rejected" }[status];
  return el("span", { class: `my-status ${cls}` }, STATUS_TEXT[status]);
}

/** 참여 멤버 아바타 묶음 (최대 3명 + 나머지 수) */
function avatarStack(names) {
  const shown = names.slice(0, 3);
  const rest = names.length - shown.length;
  return el("div", { class: "avatar-stack", "aria-label": `${names.join(", ")} 참여 중` },
    shown.map((name) => el("span", { class: "avatar", title: name, style: { backgroundColor: avatarColor(name) } }, initial(name))),
    rest > 0 ? el("span", { class: "avatar avatar-more" }, `+${rest}`) : null);
}

/** 모임 카드 하나 */
function groupCard(post, { onOpen, onBookmark }) {
  const remaining = remainingSeats(post);
  const percent = Math.min(100, Math.round((post.joinedCount / post.maxMembers) * 100));
  const statusText = post.closed ? "모집 마감" : `${remaining}자리 남음`;

  return el("article", { class: `group-card tone-${toneOf(post.category)}` },
    el("div", { class: "card-topline" },
      el("span", { class: "category-chip" }, post.categoryLabel),
      el("div", { class: "card-actions" },
        myStatusBadge(post.myApplicationStatus),
        isNewPost(post) ? el("span", { class: "new-label" }, "NEW") : null,
        el("button", {
          class: `icon-button bookmark-button ${post.bookmarked ? "is-saved" : ""}`,
          "aria-label": post.bookmarked ? "저장 취소" : "모임 저장",
          onClick: () => onBookmark(post),
        }, bookmarkIcon(post.bookmarked)),
        el("button", { class: "icon-button", "aria-label": "자세히 보기", onClick: () => onOpen(post.id) }, iconEl("ellipsis", 18)),
      ),
    ),
    el("h3", { onClick: () => onOpen(post.id) }, post.title),
    el("p", { class: "group-description" }, post.content),
    el("div", { class: "group-meta" },
      el("span", {}, iconEl("calendar-days", 15), post.schedule ?? "일정 협의 중"),
      el("span", {}, iconEl("map-pin", 15), post.place ?? "장소 협의 중"),
      post.lectureName ? el("span", {}, iconEl("book-open", 15), post.lectureName) : null,
    ),
    el("div", { class: "card-divider" }),
    el("div", { class: "card-footer" },
      avatarStack(post.memberNames),
      el("div", { class: "capacity-copy" },
        el("strong", {}, `${post.joinedCount}/${post.maxMembers}명`),
        el("span", {}, statusText)),
      el("span", { class: "deadline" }, deadlineLabel(post.deadline)),
    ),
    el("div", { class: "capacity-rail", "aria-label": `모집 진행률 ${percent}%` },
      el("span", { style: { width: `${percent}%` } })),
  );
}

// 저장된 북마크는 아이콘 안을 채움 (원본: fill="currentColor")
function bookmarkIcon(saved) {
  const svg = iconEl("bookmark", 17);
  svg.setAttribute("stroke-width", "2.1");
  if (saved) svg.setAttribute("fill", "currentColor");
  return svg;
}

/** 히어로 오른쪽 "이번 주 인기" 카드 */
function renderWeeklyPick(pick, onOpen) {
  const card = document.getElementById("weeklyPick");
  const placeNote = document.getElementById("weeklyPickPlace");
  card.replaceChildren();

  if (!pick) {
    card.append(
      el("div", { class: "feature-card-label" }, "WEEKLY PICK ", el("span", {}, "01")),
      el("h2", {}, "이번 주의", el("br"), el("span", {}, "첫 모임")),
      el("p", {}, "아직 인기 모임이 없어요.", el("br"), "먼저 시작해볼까요?"),
    );
    placeNote.lastElementChild.textContent = "어디서든";
    return;
  }

  card.style.cursor = "pointer";
  card.onclick = () => onOpen(pick.id);
  card.append(
    el("div", { class: "feature-card-label" }, "WEEKLY PICK ", el("span", {}, "01")),
    el("h2", {}, el("span", {}, pick.title)),
    el("p", {}, pick.categoryLabel, el("br"), pick.schedule ?? "일정 협의 중"),
    el("div", { class: "feature-card-bottom" },
      avatarStack(pick.memberNames),
      el("span", {}, `${pick.joinedCount}명 참여 중`)),
  );
  placeNote.lastElementChild.textContent = pick.place ?? "장소 협의 중";
}

/** 우측 레일의 최근 활동 */
function renderActivities(activities, onOpen) {
  const list = document.getElementById("activityList");
  list.replaceChildren();
  if (activities.length === 0) {
    list.append(el("p", { class: "muted-text" }, "아직 활동이 없어요. 첫 모임을 만들어보세요!"));
    return;
  }
  const tones = ["coral", "mint", "lavender"];
  activities.forEach((a, index) => {
    const verb = a.type === "POST" ? " 모임을 만들었어요" : "에 참여 신청했어요";
    list.append(el("div", { class: "activity-item", style: { cursor: "pointer" }, onClick: () => onOpen(a.postId) },
      el("span", { class: `activity-avatar ${tones[index % tones.length]}` }, a.userName.slice(0, 2)),
      el("p", {},
        el("strong", {}, `${a.userName}님`), "이 ", el("em", {}, a.postTitle), verb,
        el("span", {}, timeAgo(a.createdAt)))));
  });
}

/** 히어로의 "N명이 함께하고 있어요" 옆 아바타 */
function renderTrustAvatars(names) {
  const box = document.getElementById("trustAvatars");
  box.replaceChildren();
  const unique = [...new Set(names)].slice(0, 4);
  (unique.length ? unique : ["g"]).forEach((name) =>
    box.append(el("span", { style: { background: avatarColor(name) } }, initial(name))));
}
