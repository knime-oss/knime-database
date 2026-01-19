import DBTableSelectorWidget from "./DBTableSelectionWidget.vue";

export const injectStyles = (container: HTMLElement | ShadowRoot) => {
  const style = document.createElement("style");
  // @ts-expect-error - will be replaced by the build tool see vite.config.ts
  style.innerHTML = __INLINE_CSS_CODE__;
  // Prepend styles so they are applied before any elements that use them
  container.insertBefore(style, container.firstChild);
};

export default DBTableSelectorWidget;
