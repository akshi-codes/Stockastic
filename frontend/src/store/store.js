import { combineReducers, configureStore } from "@reduxjs/toolkit";
import { persistReducer, persistStore } from "redux-persist";
import storage from "redux-persist/lib/storage";
import session from "./sessionSlice";
export const PERSIST_ALLOWLIST = ["preferences"];
const preferences = (state = {}, action) =>
  action.type === "preferences/set" ? { ...state, ...action.payload } : state;
const rootReducer = combineReducers({
  session,
  preferences,
});
const persistConfig = {
  key: "stockastic",
  storage,
  whitelist: ["preferences"],
};
export const store = configureStore({
  reducer: persistReducer(persistConfig, rootReducer),
  middleware: (getDefault) => getDefault({ serializableCheck: false }),
});
export const persistor = persistStore(store);
