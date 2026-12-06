#!/usr/bin/env node
/** Validate the generated Messenger Pro catalogue. Run in CI before any build. */
import { readFileSync, existsSync } from "node:fs";
import { resolve } from "node:path";
import { fileURLToPath } from "node:url";
import { dirname } from "node:path";

const ROOT = resolve(dirname(fileURLToPath(import.meta.url)), "..");
const path = resolve(ROOT, "docs/feature-catalogue.json");
const catalogue = JSON.parse(readFileSync(path, "utf8"));
const errors = [];

if (catalogue.features.length !== 1000) {
  errors.push(`Expected 1000 features, found ${catalogue.features.length}`);
}

const ids = new Set();
const required = ["id", "name", "purpose", "description", "acceptanceCriteria", "dependencies", "securityRequirements", "status", "testStatus", "evidence"];
const allowedStatuses = new Set(["PLANNED", "IN PROGRESS", "IMPLEMENTED", "TESTED", "VERIFIED LIVE"]);
const allowedTestStatuses = new Set(["NOT RUN", "PASSED", "FAILED", "BLOCKED"]);

for (const [index, feature] of catalogue.features.entries()) {
  const expectedId = `MP-${String(index + 1).padStart(4, "0")}`;
  if (feature.id !== expectedId) errors.push(`Feature ${index + 1}: expected ${expectedId}, found ${feature.id}`);
  if (ids.has(feature.id)) errors.push(`Duplicate feature id: ${feature.id}`);
  ids.add(feature.id);
  for (const field of required) {
    if (!(field in feature)) errors.push(`${feature.id}: missing ${field}`);
  }
  if (!Array.isArray(feature.acceptanceCriteria) || feature.acceptanceCriteria.length < 1) errors.push(`${feature.id}: no acceptance criteria`);
  if (!Array.isArray(feature.securityRequirements) || feature.securityRequirements.length < 1) errors.push(`${feature.id}: no security requirements`);
  if (!allowedStatuses.has(feature.status)) errors.push(`${feature.id}: invalid status ${feature.status}`);
  if (!allowedTestStatuses.has(feature.testStatus)) errors.push(`${feature.id}: invalid testStatus ${feature.testStatus}`);
  if (feature.status !== "PLANNED" && (!Array.isArray(feature.evidence) || feature.evidence.length < 1)) {
    errors.push(`${feature.id}: ${feature.status} requires evidence`);
  }
  if (Array.isArray(feature.evidence)) {
    for (const item of feature.evidence) {
      if (typeof item !== "string" || item.trim() === "") {
        errors.push(`${feature.id}: evidence entries must be non-empty strings`);
      } else if (!/^https:\/\//.test(item) && !existsSync(resolve(ROOT, item))) {
        errors.push(`${feature.id}: evidence path does not exist: ${item}`);
      }
    }
  }
  if (["TESTED", "VERIFIED LIVE"].includes(feature.status) && feature.testStatus !== "PASSED") {
    errors.push(`${feature.id}: ${feature.status} requires testStatus PASSED`);
  }
}

const phases = new Map();
const categories = new Map();
for (const feature of catalogue.features) {
  phases.set(feature.phase.id, (phases.get(feature.phase.id) ?? 0) + 1);
  const key = `${feature.phase.id}/${feature.category.key}`;
  categories.set(key, (categories.get(key) ?? 0) + 1);
  for (const dependency of feature.dependencies) {
    if (!ids.has(dependency)) errors.push(`${feature.id}: unknown dependency ${dependency}`);
    if (dependency === feature.id) errors.push(`${feature.id}: depends on itself`);
  }
}
if (phases.size !== 10) errors.push(`Expected 10 phases, found ${phases.size}`);
if ([...phases.values()].some((count) => count !== 100)) errors.push("Every phase must contain exactly 100 features");
if (categories.size !== 100) errors.push(`Expected 100 categories, found ${categories.size}`);
if ([...categories.values()].some((count) => count !== 10)) errors.push("Every category must contain exactly 10 features");

if (errors.length) {
  console.error(errors.join("\n"));
  process.exit(1);
}
console.log(`Catalogue valid: ${catalogue.features.length} features, ${phases.size} phases, ${categories.size} categories.`);
