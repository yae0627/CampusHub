import { authHandlers } from "./auth";
import { userHandlers } from "./user";
import { contentHandlers } from "./content";
import { orderHandlers } from "./order";
import { interactionHandlers } from "./interaction";
import { creditHandlers } from "./credit";
import { reviewHandlers } from "./review";
import { disputeHandlers } from "./dispute";
import { adminHandlers } from "./admin";
import { messageHandlers } from "./message";

export const handlers = [
  ...authHandlers,
  ...userHandlers,
  ...contentHandlers,
  ...orderHandlers,
  ...interactionHandlers,
  ...creditHandlers,
  ...reviewHandlers,
  ...disputeHandlers,
  ...adminHandlers,
  ...messageHandlers,
];
