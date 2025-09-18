import { ref } from "vue";

type ErrorState = {
  state: "error";
  error: string;
};

type OkayState = {
  state: "okay";
  error: null;
};

type RunningState = {
  state: "running";
  error: null;
};

export type PreviewState = ErrorState | OkayState | RunningState;

export const previewState = ref<PreviewState>({
  state: "okay",
  error: null,
});

export const setErrorState = (error: string) => {
  previewState.value = { state: "error", error };
};

export const setOkayState = () => {
  previewState.value = { state: "okay", error: null };
};

export const setRunningState = () => {
  previewState.value = { state: "running", error: null };
};
