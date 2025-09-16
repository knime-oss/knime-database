<script setup lang="ts">
import { ScriptingEditor } from "@knime/scripting-editor";
</script>

<template>
  <main>
    <ScriptingEditor
      title="DB Query"
      language="sql"
      file-name="main.sql"
      :initial-pane-sizes="{
        left: 260,
        right: 0,
        bottom: 300,
      }"
    >
      <template #code-editor-controls> Run button goes here </template>
    </ScriptingEditor>
  </main>
</template>

<style>
@import url("@knime/styles/css");
</style>
