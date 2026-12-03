"use client";

import { useDispatch, useSelector, useStore } from "react-redux";
import { store } from "./store";
import type { AppDispatch, RootState } from "./store";

export const useAppDispatch = useDispatch.withTypes<AppDispatch>();
export const useAppSelector = useSelector.withTypes<RootState>();
export type AppStore = typeof store;
export const useAppStore = useStore.withTypes<AppStore>();
