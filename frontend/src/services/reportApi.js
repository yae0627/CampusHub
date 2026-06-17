import { requestJson } from "./httpClient";

/**
 * 举报接口（ReportController）。
 */

/** @param {object} payload 举报参数 */
export function createReport(payload) {
  return requestJson("/api/reports", {
    method: "POST",
    auth: true,
    body: payload,
  });
}
