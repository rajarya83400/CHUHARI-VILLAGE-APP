const { onValueWritten } = require("firebase-functions/v2/database");
const { initializeApp } = require("firebase-admin/app");
const { getMessaging } = require("firebase-admin/messaging");

initializeApp();

/**
 * Sends a HIGH-PRIORITY FCM data message to topic `chuhari_all` whenever
 * any Village Notice or News is added or updated in Firebase RTDB `/news/{newsId}`.
 * Because it's a high-priority data-only payload, Android wakes the device immediately
 * even when the screen is OFF or the app is completely closed!
 */
exports.notifyOnNewsOrNotice = onValueWritten("/news/{newsId}", async (event) => {
  const after = event.data.after.val();
  if (!after || !after.title) return null; // deleted item

  const isUpdated = event.data.before.exists();
  const isBreaking = after.isBreaking === true || after.isBreaking === "true";
  const body = (after.summary || after.fullBody || after.title).toString().slice(0, 180);

  await getMessaging().send({
    topic: "chuhari_all",
    android: {
      priority: "high",
      ttl: 3600 * 1000,
    },
    data: {
      type: isBreaking ? "notice" : "news",
      id: String(event.params.newsId),
      title: String(after.title),
      body: body,
      author: String(after.author || ""),
      isBreaking: String(isBreaking),
      isUpdated: String(isUpdated),
      open_tab: "news",
    },
  });
  return null;
});

/**
 * Sends a HIGH-PRIORITY FCM data message to topic `chuhari_all` whenever
 * a Village Complaint is submitted or Mukhiya updates its status/remark.
 */
exports.notifyOnComplaint = onValueWritten("/complaints/{complaintId}", async (event) => {
  const after = event.data.after.val();
  if (!after || !after.title) return null; // deleted item

  const before = event.data.before.val();
  const isUpdated = Boolean(before);

  // Skip upvote-only updates so users don't get spammed when someone taps Like/Upvote
  if (
    isUpdated &&
    before.status === after.status &&
    (before.officialRemark || "") === (after.officialRemark || "") &&
    before.title === after.title
  ) {
    return null;
  }

  const statusMap = {
    IN_REVIEW: "जाँच में",
    IN_PROGRESS: "काम जारी",
    RESOLVED: "हल हो गई",
    SUBMITTED: "दर्ज हुई",
  };
  const statusLabel = statusMap[String(after.status || "SUBMITTED").toUpperCase()] || "दर्ज हुई";

  await getMessaging().send({
    topic: "chuhari_all",
    android: {
      priority: "high",
      ttl: 3600 * 1000,
    },
    data: {
      type: "complaint",
      id: String(event.params.complaintId),
      title: String(after.title),
      body: String(after.officialRemark || after.description || after.title).slice(0, 180),
      wardLocation: String(after.wardLocation || ""),
      author: String(after.reporterName || ""),
      status: statusLabel,
      isUpdated: String(isUpdated),
      open_tab: "complaints",
    },
  });
  return null;
});
