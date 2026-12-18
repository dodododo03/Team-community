// 홈 화면의 모달: 모임 만들기/수정, 모임 상세(지원·댓글·지원자 관리), 내 활동
// app 객체(home.js)에서 me(로그인 유저), reload()(목록 새로고침) 를 받아 씀

// ===== 모달 공통 =====
function closeModal() {
  document.getElementById("modalRoot").replaceChildren();
  document.removeEventListener("keydown", closeOnEscape);
}

function closeOnEscape(event) {
  if (event.key === "Escape") closeModal();
}

// refresh: 이미 열린 모달 내용을 새로 그릴 때 (애니메이션 없이, 스크롤 위치 유지)
function openModal(extraClass, labelledBy, ...content) {
  const previous = document.querySelector("#modalRoot .create-modal");
  const refresh = previous?.dataset.key === extraClass;
  const scrollTop = refresh ? previous.scrollTop : 0;
  closeModal();
  const dialog = el("section", {
    class: `create-modal ${extraClass}`, role: "dialog", "aria-modal": "true", "aria-labelledby": labelledBy,
    onMousedown: (event) => event.stopPropagation(),
  }, ...content);
  dialog.dataset.key = extraClass;
  document.getElementById("modalRoot").append(
    el("div", { class: `modal-backdrop ${refresh ? "no-anim" : ""}`, role: "presentation", onMousedown: closeModal }, dialog));
  dialog.scrollTop = scrollTop;
  document.addEventListener("keydown", closeOnEscape);
  return dialog;
}

function modalHeader(eyebrow, title, titleId) {
  return el("div", { class: "modal-header" },
    el("div", {}, el("span", { class: "eyebrow" }, eyebrow), el("h2", { id: titleId }, title)),
    el("button", { class: "icon-button close-button", "aria-label": "닫기", onClick: closeModal }, iconEl("x", 20)));
}

// ===== 모임 만들기 / 수정 =====
function openPostForm(app, existing = null) {
  if (!app.me) {
    goLogin();
    return;
  }
  // 라벨 글자와 "선택" 같은 안내를 한 줄로 묶음 (라벨이 세로 flex 라서 따로 두면 줄이 나뉨)
  const field = (label, input, hint) =>
    el("label", {}, el("span", {}, label, hint ? el("span", { class: "field-hint" }, ` ${hint}`) : null), input);

  const category = el("select", { name: "category" },
    CATEGORIES.filter((c) => c.code !== "ALL").map((c) => el("option", { value: c.code }, c.label)));
  const title = el("input", { name: "title", maxlength: "200", placeholder: "예: 같이 포트폴리오 완성할 디자이너 구해요" });
  const content = el("textarea", { name: "content", rows: "3", placeholder: "어떤 사람들과 무엇을 하고 싶은지 알려주세요." });
  const lectureName = el("input", { name: "lectureName", placeholder: "예: 자료구조" });
  const schedule = el("input", { name: "schedule", maxlength: "100", placeholder: "예: 11/18 (월) 19:00" });
  const place = el("input", { name: "place", maxlength: "100", placeholder: "예: 도서관 3층, 온라인" });
  const maxMembers = el("input", { name: "maxMembers", type: "number", min: "2", max: "50", value: "4" });
  const deadline = el("input", { name: "deadline", type: "date" });
  const error = el("p", { class: "form-error", role: "alert" });
  const submit = el("button", { type: "submit", class: "primary-button" },
    existing ? "수정 완료" : "모임 올리기", iconEl("arrow-right", 16));

  title.addEventListener("input", () => { error.textContent = ""; });

  if (existing) {
    category.value = existing.category;
    title.value = existing.title;
    content.value = existing.content;
    lectureName.value = existing.lectureName ?? "";
    schedule.value = existing.schedule ?? "";
    place.value = existing.place ?? "";
    maxMembers.value = existing.maxMembers;
    deadline.value = existing.deadline ?? "";
  }

  const form = el("form", {
    novalidate: true,
    onSubmit: async (event) => {
      event.preventDefault();
      if (!title.value.trim()) {
        error.textContent = "모임 제목을 먼저 적어주세요.";
        title.focus();
        return;
      }
      const body = {
        category: category.value,
        title: title.value.trim(),
        content: content.value.trim(),
        lectureName: lectureName.value.trim() || null,
        schedule: schedule.value.trim() || null,
        place: place.value.trim() || null,
        maxMembers: Number(maxMembers.value),
        deadline: deadline.value || null,
      };
      submit.disabled = true;
      try {
        if (existing) {
          await api("PUT", `/api/posts/${existing.id}`, body);
          toast("모임 정보를 수정했어요.", { iconName: "check" });
          await app.reload();
          openDetail(app, existing.id);
        } else {
          const id = await api("POST", "/api/posts", body);
          toast("새 모임이 피드에 추가되었어요.", { iconName: "check" });
          closeModal();
          await app.reload();
          app.highlight(id);
        }
      } catch (e) {
        error.textContent = e instanceof ApiError ? e.message : "네트워크 오류가 발생했어요.";
        submit.disabled = false;
      }
    },
  },
    field("어떤 모임인가요?", category),
    field("모임 제목", title),
    field("한 줄 소개", content, "선택"),
    el("div", { class: "form-row" }, field("일정", schedule, "선택"), field("장소", place, "선택")),
    el("div", { class: "form-row" }, field("모집 인원 (나 포함)", maxMembers), field("모집 마감일", deadline, "선택")),
    field("관련 수업", lectureName, "팀플이라면"),
    error,
    el("div", { class: "modal-footer" },
      el("button", { type: "button", class: "text-button", onClick: closeModal }, "나중에 할게요"),
      submit));

  openModal("", "create-title",
    modalHeader("GATHER PEOPLE, GATHER IDEAS", existing ? "모임 정보 수정" : "새 모임 만들기", "create-title"),
    el("p", { class: "modal-intro" }, "같이하고 싶은 일을 적어주세요. 나와 맞는 사람들이 찾아올 거예요."),
    form);
  title.focus();
}

// ===== 모임 상세 =====
async function openDetail(app, postId) {
  let post, comments;
  try {
    [post, comments] = await Promise.all([
      api("GET", `/api/posts/${postId}`),
      api("GET", `/api/posts/${postId}/comments`),
    ]);
  } catch (e) {
    toastError(e);
    if (e.status === 404) await app.reload(); // 그 사이 삭제된 글
    return;
  }
  const isWriter = app.me && post.authorId === app.me.id;
  let applications = [];
  if (isWriter) {
    try {
      applications = await api("GET", `/api/posts/${postId}/applications`);
    } catch (e) {
      toastError(e);
    }
  }

  const refresh = async () => {
    await app.reload();
    await openDetail(app, postId);
  };

  const meta = el("div", { class: "detail-meta" },
    el("span", {}, iconEl("calendar-days", 15), post.schedule ?? "일정 협의 중"),
    el("span", {}, iconEl("map-pin", 15), post.place ?? "장소 협의 중"),
    el("span", {}, iconEl("clock-3", 15), post.deadline ? `${post.deadline} 마감 (${deadlineLabel(post.deadline)})` : "상시 모집"),
    el("span", {}, iconEl("book-open", 15), post.lectureName ?? "관련 수업 없음"));

  const percent = Math.min(100, Math.round((post.joinedCount / post.maxMembers) * 100));
  const members = el("div", { class: "detail-section" },
    el("h3", {}, "함께하는 사람", el("small", {}, `${post.joinedCount}/${post.maxMembers}명 · ${post.closed ? "모집 마감" : `${remainingSeats(post)}자리 남음`}`)),
    el("div", { class: "members-row" },
      avatarStack(post.memberNames),
      el("span", { class: "member-names" }, post.memberNames.join(", "))),
    el("div", { class: "capacity-rail", style: { marginTop: "14px" } }, el("span", { style: { width: `${percent}%` } })));

  openModal(`detail-modal tone-${toneOf(post.category)}`, "detail-title",
    modalHeader(post.categoryLabel, post.title, "detail-title"),
    el("p", { class: "detail-author", style: { marginTop: "6px" } }, `${post.author} · ${timeAgo(post.createdAt)}`),
    meta,
    el("p", { class: "detail-content" }, post.content),
    members,
    isWriter ? writerSection(app, post, applications, refresh) : applySection(app, post, refresh),
    commentSection(app, post, comments, refresh));
}

// 작성자: 수정/삭제 + 지원자 관리
function writerSection(app, post, applications, refresh) {
  const decide = async (application, status) => {
    try {
      await api("PUT", `/api/applications/${application.id}/status?status=${status}`);
      toast(status === "ACCEPTED" ? `${application.applicantUsername}님을 팀원으로 맞이했어요.` : "지원을 거절했어요.",
        { iconName: "check" });
      await refresh();
    } catch (e) {
      toastError(e);
    }
  };

  const list = applications.length === 0
    ? el("p", { class: "muted-text" }, "아직 지원자가 없어요. 조금만 기다려볼까요?")
    : el("div", { class: "applicant-list" }, applications.map((a) =>
      el("div", { class: "applicant-item" },
        el("span", { class: "avatar", style: { backgroundColor: avatarColor(a.applicantUsername) } }, initial(a.applicantUsername)),
        el("div", { class: "applicant-body" },
          el("strong", {}, a.applicantUsername),
          el("small", {}, [a.applicantMajor, timeAgo(a.createdAt)].filter(Boolean).join(" · ")),
          el("p", {}, a.message || "(지원 메시지 없음)")),
        el("div", { class: "applicant-buttons" },
          a.status === "PENDING"
            ? [el("button", { class: "mini-button", onClick: () => decide(a, "REJECTED") }, "거절"),
              el("button", { class: "mini-button accept", onClick: () => decide(a, "ACCEPTED") }, "승인")]
            : myStatusBadge(a.status)))));

  const remove = async () => {
    if (!confirm("이 모임을 삭제할까요? 댓글과 지원 내역도 함께 사라져요.")) return;
    try {
      await api("DELETE", `/api/posts/${post.id}`);
      toast("모임을 삭제했어요.", { iconName: "trash-2" });
      closeModal();
      await app.reload();
    } catch (e) {
      toastError(e);
    }
  };

  return el("div", { class: "detail-section" },
    el("h3", {}, "지원자 관리", el("small", {}, `${applications.length}명 지원`)),
    list,
    el("div", { class: "detail-actions" },
      el("button", { class: "danger-button", onClick: remove }, iconEl("trash-2", 15), "삭제"),
      el("button", { class: "ghost-button", onClick: () => openPostForm(app, post) }, iconEl("pencil", 15), "수정")));
}

// 다른 사람: 지원하기
function applySection(app, post, refresh) {
  const section = el("div", { class: "detail-section" }, el("h3", {}, "참여 신청"));

  if (!app.me) {
    section.append(el("div", { class: "notice-box" }, "로그인하면 이 모임에 지원할 수 있어요.",
      el("button", { class: "primary-button", onClick: goLogin }, "로그인")));
  } else if (post.myApplicationStatus) {
    section.append(el("div", { class: "notice-box" }, "이미 지원한 모임이에요.", myStatusBadge(post.myApplicationStatus)));
  } else if (post.closed) {
    section.append(el("div", { class: "notice-box" }, "모집이 마감된 모임이에요."));
  } else {
    const message = el("textarea", { rows: "2", maxlength: "255", placeholder: "간단한 자기소개나 각오를 남겨주세요. (선택)" });
    const button = el("button", { class: "primary-button" }, "지원하기", iconEl("send", 15));
    button.addEventListener("click", async () => {
      button.disabled = true;
      try {
        await api("POST", `/api/posts/${post.id}/applications`, { message: message.value.trim() });
        toast("지원했어요! 작성자가 확인하면 알려드릴게요.", { iconName: "check" });
        await refresh();
      } catch (e) {
        toastError(e);
        button.disabled = false;
      }
    });
    section.append(el("div", { class: "apply-box" }, message, el("div", { class: "detail-actions" }, button)));
  }
  return section;
}

// 댓글
function commentSection(app, post, comments, refresh) {
  const list = comments.length === 0
    ? el("p", { class: "muted-text", style: { marginBottom: "14px" } }, "첫 댓글을 남겨보세요.")
    : el("div", { class: "comment-list" }, comments.map((c) =>
      el("div", { class: "comment-item" },
        el("span", { class: "avatar", style: { backgroundColor: avatarColor(c.author) } }, initial(c.author)),
        el("div", { class: "comment-body" },
          el("strong", {}, c.author), el("small", {}, timeAgo(c.createdAt)),
          el("p", {}, c.content)))));

  let form;
  if (app.me) {
    const input = el("input", { maxlength: "255", placeholder: "궁금한 점을 물어보세요", "aria-label": "댓글 입력" });
    form = el("form", {
      class: "comment-form",
      onSubmit: async (event) => {
        event.preventDefault();
        if (!input.value.trim()) return;
        try {
          await api("POST", `/api/posts/${post.id}/comments`, { content: input.value.trim() });
          await refresh();
        } catch (e) {
          toastError(e);
        }
      },
    }, input, el("button", { type: "submit", class: "primary-button" }, "등록"));
  } else {
    form = el("p", { class: "muted-text" }, "댓글은 ", el("button", { class: "link-button", onClick: goLogin }, "로그인"), " 후 남길 수 있어요.");
  }

  return el("div", { class: "detail-section" },
    el("h3", {}, "댓글", el("small", {}, `${comments.length}개`)), list, form);
}

// ===== 내 활동 =====
async function openMyActivity(app, tab = "posts") {
  if (!app.me) {
    goLogin();
    return;
  }
  const tabs = [
    { key: "posts", label: "내가 만든 모임", url: "/api/users/me/posts" },
    { key: "applications", label: "지원한 모임", url: "/api/users/me/applications" },
    { key: "bookmarks", label: "저장한 모임", url: "/api/users/me/bookmarks" },
  ];
  const current = tabs.find((t) => t.key === tab);

  let items;
  try {
    items = await api("GET", current.url);
  } catch (e) {
    toastError(e);
    return;
  }

  const row = (title, sub, right, postId) =>
    el("button", { class: "mini-item", onClick: () => openDetail(app, postId) },
      el("div", {}, el("strong", {}, title), el("small", {}, sub)), right);

  const list = items.length === 0
    ? el("p", { class: "muted-text" }, {
      posts: "아직 만든 모임이 없어요.", applications: "아직 지원한 모임이 없어요.", bookmarks: "저장한 모임이 없어요.",
    }[tab])
    : el("div", { class: "mini-list" }, items.map((item) => tab === "applications"
      ? row(item.postTitle, `${item.categoryLabel} · ${timeAgo(item.createdAt)}`, myStatusBadge(item.status), item.postId)
      : row(item.title, `${item.categoryLabel} · ${item.joinedCount}/${item.maxMembers}명`,
        el("span", { class: "deadline" }, deadlineLabel(item.deadline)), item.id)));

  openModal("activity-modal", "activity-title",
    modalHeader(`${app.me.username}님의`, "내 활동", "activity-title"),
    el("div", { class: "tab-row", role: "tablist" }, tabs.map((t) =>
      el("button", {
        class: `tab-button ${t.key === tab ? "active" : ""}`, role: "tab", "aria-selected": String(t.key === tab),
        onClick: () => openMyActivity(app, t.key),
      }, t.label))),
    list);
}
