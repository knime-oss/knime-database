/**
 * Preview state management for SQL query execution
 *
 * Manages three distinct states for database query preview:
 * - error: Query execution failed with error message
 * - okay: Ready to execute or results displayed successfully after query execution.
 * - running: Query is currently executing
 */
import { ref } from "vue";

/**
 * Error state - Query execution failed
 */
type ErrorState = {
  state: "error";
  /** The error message to display */
  error: string;
  /** The parsed query with LIMIT clause, if available */
  limitQuery: string | null;
};

/**
 * Okay state - Ready to execute or successfully completed
 * No error or query information is stored in this state
 */
type OkayState = {
  state: "okay";
  error: null;
  limitQuery: null;
};

/**
 * Running state - Query is currently executing
 * No error or query information is available yet
 */
type RunningState = {
  state: "running";
  error: null;
  limitQuery: null;
};

export type PreviewState = ErrorState | OkayState | RunningState;

/**
 * Reactive preview state
 * Shared across components to manage SQL query execution state
 */
export const previewState = ref<PreviewState>({
  state: "okay",
  error: null,
  limitQuery: null,
});

/**
 * Sets the preview state to error
 * @param error - Error message from query execution
 * @param limitQuery - The parsed query with LIMIT clause for preview
 */
export const setErrorState = (error: string, limitQuery: string | null) => {
  previewState.value = { state: "error", error, limitQuery };
};

/**
 * Sets the preview state to okay
 * Used after successful query execution or when canceling a running query
 */
export const setOkayState = () => {
  previewState.value = { state: "okay", error: null, limitQuery: null };
};

/**
 * Sets the preview state to running
 * Called when query execution begins
 */
export const setRunningState = () => {
  previewState.value = { state: "running", error: null, limitQuery: null };
};
