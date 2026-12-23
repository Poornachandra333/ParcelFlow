// The browser simulation adapter is kept in frontend/shared so the existing
// frontend Docker build context can resolve it without including the repository root.
export { createSimulationAdapter } from "../../frontend/shared/simulation-api.js";
