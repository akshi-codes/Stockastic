import { createSlice } from "@reduxjs/toolkit";
export const SESSION_STATES = [
  "bootstrapping",
  "anonymous",
  "authenticated",
  "expired",
  "revoked",
  "unavailable",
  "signed-out",
];
const initialState = {
  status: "bootstrapping",
  user: null,
  claims: [],
  lastCheckedAt: null,
  generation: 0,
};
const isCurrent = (state, action) => !Number.isSafeInteger(action.payload?.generation)
  || action.payload.generation >= state.generation;
export const sessionSlice = createSlice({
  name: "session",
  initialState,
  reducers: {
    bootstrapping: (s, a) => {
      if (!isCurrent(s, a)) return;
      s.status = "bootstrapping";
      if (Number.isSafeInteger(a.payload?.generation)) s.generation = a.payload.generation;
    },
    anonymous: (s, a) => {
      if (!isCurrent(s, a)) return;
      s.status = "anonymous";
      s.user = null;
      s.claims = [];
      if (Number.isSafeInteger(a.payload?.generation)) s.generation = a.payload.generation;
    },
    authenticated: (s, a) => {
      if (!isCurrent(s, a)) return;
      s.status = "authenticated";
      s.user = a.payload?.user || null;
      s.claims = a.payload?.claims || [];
      s.lastCheckedAt = a.payload?.lastCheckedAt || new Date().toISOString();
      if (Number.isSafeInteger(a.payload?.generation)) s.generation = a.payload.generation;
    },
    expired: (s, a) => {
      if (!isCurrent(s, a)) return;
      s.status = "expired";
      s.user = null;
      s.claims = [];
      if (Number.isSafeInteger(a.payload?.generation)) s.generation = a.payload.generation;
    },
    revoked: (s, a) => {
      if (!isCurrent(s, a)) return;
      s.status = "revoked";
      s.user = null;
      s.claims = [];
      if (Number.isSafeInteger(a.payload?.generation)) s.generation = a.payload.generation;
    },
    unavailable: (s, a) => {
      if (!isCurrent(s, a)) return;
      s.status = "unavailable";
      s.user = null;
      s.claims = [];
      if (Number.isSafeInteger(a.payload?.generation)) s.generation = a.payload.generation;
    },
    signedOut: (s, a) => ({ ...initialState, status: "signed-out", generation: a.payload?.generation ?? s.generation + 1 }),
  },
});
export const {
  bootstrapping,
  anonymous,
  authenticated,
  expired,
  revoked,
  unavailable,
  signedOut,
} = sessionSlice.actions;
export const selectSessionStatus = (state) => state.session.status;
export const selectIsAuthenticated = (state) =>
  state.session.status === "authenticated";
export const selectSessionClaims = (state) => state.session.claims;
export const selectCanAccess = (state, authorization = "public") =>
  authorization === "public" ||
  (authorization === "authenticated" && selectIsAuthenticated(state)) ||
  state.session.claims.includes(authorization);
export default sessionSlice.reducer;
