# External Sort Engine in Java

[![Java CI](https://github.com/ErkinTunc/External-Sort-Java/actions/workflows/ci.yml/badge.svg?branch=refactor%2Ftest-quality)](https://github.com/ErkinTunc/External-Sort-Java/actions/workflows/ci.yml)

**A disk-backed CSV sorting engine that processes data in bounded-size batches instead of loading the entire dataset into memory.**

Originally developed for an Advanced Databases course at Université Clermont Auvergne, then refactored with regression tests, mutation testing and continuous integration.

## See it in action

Sort **34,990 French municipality records** by region and
municipality name using a cache of only **10 rows**.

```bash
./gradlew run --args="data/communes.csv REG;COM TXT;TXT"
```

<!--
<p align="center">
  <a href="docs/imgs/demos/external-sort-demo.png">
    <img src="docs/imgs/demos/external-sort-demo.png"
         alt="External sort demonstration" width="650">
  </a>
</p>
-->

<div align="center">

| Metric | Result |
| :--- | :---: |
| Records processed | 34,990 |
| Cache capacity | 10 rows |
| Initial sorted fragments | 3,499 |
| Merge passes | 4 |
| Final sorted fragments | 1 |

**Merge progression**

`3,499 -> 389 -> 44 -> 5 -> 1`

</div>

The final sorted dataset is saved to `output/sorted.csv`.

## Test results

<div align="center">

| Metric | Before refactoring | After refactoring |
| :--- | :---: | :---: |
| Automated tests | 95 | **108 passing** |
| PIT line coverage | 86% | **94%** |
| Mutation coverage (PIT) | 71% | **84%** |
| Test strength (PIT) | 80% | **86%** |

**JaCoCo:** 95% instruction coverage · 89% branch coverage.

[Baseline CI results](https://github.com/ErkinTunc/External-Sort-Java/actions/runs/49022686036) · [Refactored CI results](https://github.com/ErkinTunc/External-Sort-Java/actions/runs/49126257817)

</div>

## Engineering highlights

- **Bounded-memory sorting:** Generate sorted disk fragments and merge up to `M - 1` fragments per group with a configurable cache of `M` rows.
- **Correct comparator ordering:** Fixed non-transitive numeric/text comparisons and integer overflow using `BigInteger`.
- **Reliable fragment management:** Removed shared mutable cache capacity, prevented temporary directory collisions and fixed incomplete cache cleanup after merging.
- **Maintainability and testing:** Separated CLI, sorting and comparison responsibilities; added regression tests and automated quality reports with GitHub Actions.

## How it works

```mermaid
flowchart LR
    A[Input CSV] --> B[Sort batches of M rows]
    B --> C[Sorted disk fragments]
    C --> D[Multi-pass merge]
    D --> E[Sorted CSV]
```

Supports multi-column sorting, stable merging, UTF-8 files and three comparison modes: `TXT`, `NUM` and `AUTO`. The latter two order empty values first, then digit-only numeric values, then text.

[Sorting engine](src/main/java/external_sort/ExternalSort.java) · [Comparator](src/main/java/external_sort/Comparateur.java) · [Unit tests](src/test/unit/java/external_sort) · [Integration tests](src/test/integration/java/external_sort)

## Run and test

Requires Java 26, as used in CI. The Gradle Wrapper is included.

```bash
./gradlew run --args="data/communes.csv REG;PMUN TXT;NUM"
./gradlew clean test jacocoTestReport pitest
```

On Windows PowerShell, replace `./gradlew` with `.\gradlew.bat`.

<details>
<summary><strong>Reports and current limitations</strong></summary>

| Report | Local path |
| :--- | :--- |
| JUnit | `build/reports/tests/test/index.html` |
| JaCoCo | `build/reports/jacoco/test/html/index.html` |
| PIT | `build/reports/pitest/index.html` |

The project handles semicolon-separated files with consistent row widths and does not support quoted separators or multiline CSV fields. Cache capacity is measured in rows, not bytes. Signed and decimal values are treated as text in `NUM` and `AUTO` modes.

Use a separate input file from `output/sorted.csv`. The output path is shared, so simultaneous sorting runs are not supported. Header-only files leave existing output unchanged. Intermediate fragments are cleaned up when possible; final fragments and run directories remain on disk.

No throughput or memory-usage benchmarks have been published. A more visual CLI demonstration is planned.

</details>

**Stack:** `Java` · `Gradle` · `JUnit 5` · `JaCoCo` · `PIT` · `GitHub Actions`

[Original assignment](docs/tp2.pdf) · [Assignment answers](docs/TP2_Reponses_Erkin_Tunc_Boya.pdf) · [License](LICENSE)
