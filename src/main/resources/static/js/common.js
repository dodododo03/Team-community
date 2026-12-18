// 모든 화면에서 같이 쓰는 도우미 함수들

/** 서버 API 호출. 실패하면 서버가 보낸 message 를 담은 ApiError 를 던진다. */
class ApiError extends Error {
  constructor(status, message) {
    super(message);
    this.status = status;
  }
}

async function api(method, url, body) {
  const options = { method, headers: {} };
  if (body !== undefined) {
    options.headers["Content-Type"] = "application/json";
    options.body = JSON.stringify(body);
  }
  const response = await fetch(url, options);
  const text = await response.text();
  let data = null;
  try {
    data = text ? JSON.parse(text) : null;
  } catch {
    data = null;
  }
  if (!response.ok) {
    throw new ApiError(response.status, data?.message ?? "요청을 처리하지 못했어요. 잠시 후 다시 시도해주세요.");
  }
  return data;
}

/**
 * 화면 요소 만들기. 문자열 자식은 항상 "글자"로만 들어간다 (textContent) → XSS 안전.
 * 예: el("p", { class: "muted" }, "안녕", el("strong", {}, 이름))
 * 아이콘은 iconEl("search") 로 만든다 (우리가 가진 고정 SVG 만 사용).
 */
function el(tag, attrs = {}, ...children) {
  const node = document.createElement(tag);
  for (const [key, value] of Object.entries(attrs)) {
    if (value === undefined || value === null || value === false) continue;
    if (key.startsWith("on") && typeof value === "function") {
      node.addEventListener(key.slice(2).toLowerCase(), value);
    } else if (key === "style" && typeof value === "object") {
      Object.assign(node.style, value);
    } else if (value === true) {
      node.setAttribute(key, "");
    } else {
      node.setAttribute(key, String(value));
    }
  }
  appendChildren(node, children);
  return node;
}

function appendChildren(node, children) {
  for (const child of children.flat()) {
    if (child === undefined || child === null || child === false) continue;
    node.append(child instanceof Node ? child : document.createTextNode(String(child)));
  }
}

function iconEl(name, size = 18) {
  const template = document.createElement("template");
  template.innerHTML = icon(name, size); // icons.js 의 고정 SVG (사용자 입력 아님)
  return template.content.firstChild;
}

/** 화면 아래에 잠깐 떴다 사라지는 알림 (원본의 sonner 토스트 대체) */
function toast(message, { type = "info", iconName } = {}) {
  let area = document.querySelector(".toast-area");
  if (!area) {
    area = el("div", { class: "toast-area", role: "status", "aria-live": "polite" });
    document.body.append(area);
  }
  const item = el("div", { class: `toast ${type === "error" ? "error" : ""}` },
    iconName ? iconEl(iconName, 16) : null, message);
  area.append(item);
  setTimeout(() => item.remove(), 2600);
}

function toastError(error) {
  toast(error instanceof ApiError ? error.message : "네트워크 오류가 발생했어요.", { type: "error" });
}

// ===== 표시용 형식 =====

const AVATAR_COLORS = ["#ffd4cc", "#c9e9de", "#d9d2f7", "#ffe0a9", "#d8e8f7", "#f5cfee"];

function avatarColor(name) {
  let sum = 0;
  for (const ch of name ?? "") sum += ch.charCodeAt(0);
  return AVATAR_COLORS[sum % AVATAR_COLORS.length];
}

function initial(name) {
  return (name ?? "?").trim().slice(0, 1) || "?";
}

/** "3분 전", "2시간 전", "11/18" */
function timeAgo(isoString) {
  if (!isoString) return "";
  const date = new Date(isoString);
  const diffMinutes = Math.floor((Date.now() - date.getTime()) / 60000);
  if (diffMinutes < 1) return "방금 전";
  if (diffMinutes < 60) return `${diffMinutes}분 전`;
  const diffHours = Math.floor(diffMinutes / 60);
  if (diffHours < 24) return `${diffHours}시간 전`;
  const diffDays = Math.floor(diffHours / 24);
  if (diffDays < 7) return `${diffDays}일 전`;
  return `${date.getMonth() + 1}/${date.getDate()}`;
}

/** 마감일 → "D-3", "D-day", "마감" / 마감일 없으면 "상시" */
function deadlineLabel(deadline) {
  if (!deadline) return "상시";
  const today = new Date();
  today.setHours(0, 0, 0, 0);
  const [y, m, d] = deadline.split("-").map(Number);
  const diffDays = Math.round((new Date(y, m - 1, d) - today) / 86400000);
  if (diffDays < 0) return "마감";
  if (diffDays === 0) return "D-day";
  return `D-${diffDays}`;
}

/** 로그인 후 돌아올 주소 (다른 사이트로 보내는 주소는 무시 → 오픈 리다이렉트 방지) */
function safeNextPath() {
  const next = new URLSearchParams(location.search).get("next");
  return next && next.startsWith("/") && !next.startsWith("//") && !next.startsWith("/\\") ? next : "/";
}

function goLogin() {
  location.href = `/login?next=${encodeURIComponent(location.pathname + location.search)}`;
}
