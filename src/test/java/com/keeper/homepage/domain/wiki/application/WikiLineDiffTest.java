package com.keeper.homepage.domain.wiki.application;

import static com.keeper.homepage.domain.wiki.application.WikiLineDiff.MAX_LINE_COUNT;
import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import java.util.concurrent.TimeUnit;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

class WikiLineDiffTest {

  @Test
  void identicalContentHasNoChanges() {
    assertThat(WikiLineDiff.between("a\nb\nc", "a\nb\nc")).isEqualTo(new WikiLineDiff(0, 0));
  }

  @Test
  void pureInsertCountsOnlyAddedLines() {
    assertThat(WikiLineDiff.between("a\nd", "a\nb\nc\nd")).isEqualTo(new WikiLineDiff(2, 0));
  }

  @Test
  void pureDeleteCountsOnlyRemovedLines() {
    assertThat(WikiLineDiff.between("a\nb\nc\nd", "a\nd")).isEqualTo(new WikiLineDiff(0, 2));
  }

  @Test
  void changedLineCountsAsOneRemovedAndOneAdded() {
    assertThat(WikiLineDiff.between("a\nb\nc", "a\nB\nc")).isEqualTo(new WikiLineDiff(1, 1));
  }

  @Test
  void mixedEditsAreSummedOverAllDeltas() {
    // b → B (1/1), e 삭제 (0/1), f 뒤에 g 추가 (1/0)
    assertThat(WikiLineDiff.between("a\nb\nc\nd\ne\nf", "a\nB\nc\nd\nf\ng"))
        .isEqualTo(new WikiLineDiff(2, 2));
  }

  @Test
  void emptyToContentAddsEveryLine() {
    assertThat(WikiLineDiff.between("", "a\nb\nc\n")).isEqualTo(new WikiLineDiff(3, 0));
  }

  @Test
  void contentToEmptyRemovesEveryLine() {
    assertThat(WikiLineDiff.between("a\nb\nc\n", "")).isEqualTo(new WikiLineDiff(0, 3));
  }

  @Test
  void emptyToEmptyHasNoChanges() {
    assertThat(WikiLineDiff.between("", "")).isEqualTo(new WikiLineDiff(0, 0));
  }

  @Test
  void lineSeparatorsAreNotContent() {
    assertThat(WikiLineDiff.between("a\r\nb\r\nc", "a\nb\nc")).isEqualTo(new WikiLineDiff(0, 0));
    assertThat(WikiLineDiff.between("a\rb\rc", "a\nb\nc")).isEqualTo(new WikiLineDiff(0, 0));
    assertThat(WikiLineDiff.between("a\r\nb\r\nc", "a\r\nB\r\nc")).isEqualTo(new WikiLineDiff(1, 1));
  }

  @Test
  void trailingNewlineOnlyChangeHasNoChanges() {
    assertThat(WikiLineDiff.between("a\nb", "a\nb\n")).isEqualTo(new WikiLineDiff(0, 0));
    assertThat(WikiLineDiff.between("a\nb\n", "a\nb")).isEqualTo(new WikiLineDiff(0, 0));
  }

  @Test
  void blankLinesAreLines() {
    assertThat(WikiLineDiff.between("a\nb", "a\n\n\nb")).isEqualTo(new WikiLineDiff(2, 0));
    assertThat(WikiLineDiff.between("", "\n")).isEqualTo(new WikiLineDiff(1, 0));
  }

  @Test
  void countsSaturateAtMaxLineCount() {
    assertThat(WikiLineDiff.between("", lines("n", 999))).isEqualTo(new WikiLineDiff(999, 0));
    assertThat(WikiLineDiff.between("", lines("n", 1000))).isEqualTo(new WikiLineDiff(MAX_LINE_COUNT, 0));
    assertThat(WikiLineDiff.between(lines("o", 5000), "")).isEqualTo(new WikiLineDiff(0, MAX_LINE_COUNT));
  }

  /**
   * 실제 값 (999, 500): D = 1499 = 2·999 − |999 − 500| 로 탐색 한도와 정확히 같다. 한도에서 끊으면 removed가 501로
   * 나오므로(중단 하한 1000 − 499) 경계에서 탐색이 끝까지 도는지 확인된다.
   */
  @Test
  void searchExactlyAtEditDistanceLimitIsExact() {
    String previous = "공통\n" + lines("o", 500);
    String current = "공통\n" + lines("n", 999);

    assertThat(WikiLineDiff.between(previous, current)).isEqualTo(new WikiLineDiff(999, 500));
  }

  /**
   * 실제 값 (1001, 1): A1..A10 이 X 앞에서 뒤로 옮겨져 LCS = 10. 줄 수 차이 1000이라 탐색 한도는 998인데 D = 1002 →
   * 탐색 중단. 큰 쪽(added)은 999, 작은 쪽(removed)은 멀티셋 하한 = 11 − 11 = 0 (실제 1보다 작은, 문서화된 하한).
   */
  @Test
  void abandonedSearchReportsMaxForLargerSideAndMultisetLowerBoundForSmallerSide() {
    String previous = lines("A", 10) + "X\n";
    String current = "X\n" + lines("B", 1000) + lines("A", 10);

    assertThat(WikiLineDiff.between(previous, current)).isEqualTo(new WikiLineDiff(MAX_LINE_COUNT, 0));
    assertThat(WikiLineDiff.between(current, previous)).isEqualTo(new WikiLineDiff(0, MAX_LINE_COUNT));
  }

  /**
   * 실제 값 (1000, 500): D = 1500 > 한도 1498 → 탐색 중단. 줄 이동이 없어 멀티셋 하한이 정확하다(500).
   */
  @Test
  void abandonedSearchIsExactAfterCapWhenNoLinesMoved() {
    String previous = "공통\n" + lines("o", 500) + "끝\n";
    String current = "공통\n" + lines("n", 1000) + "끝\n";

    assertThat(WikiLineDiff.between(previous, current)).isEqualTo(new WikiLineDiff(MAX_LINE_COUNT, 500));
    assertThat(WikiLineDiff.between(current, previous)).isEqualTo(new WikiLineDiff(500, MAX_LINE_COUNT));
  }

  @Test
  void hugeSizeDifferenceSkipsSearch() {
    String previous = "a\nb\nc\n";
    String current = "b\n" + lines("n", 5000) + "a\n";

    // 줄 수 차이 4999 > 2·999 라 Myers 없이 추정: removed = 멀티셋 하한 3 − |{a, b}| = 1 (실제는 LCS = 1 이라 2).
    assertThat(WikiLineDiff.between(previous, current)).isEqualTo(new WikiLineDiff(MAX_LINE_COUNT, 1));
  }

  /**
   * 200,000자 상한의 적대적 입력. 한도 없는 Myers는 수십 초~수 분이 걸리는 입력이라 시간 제한으로 탐색 중단이 동작하는지 본다.
   * Myers 루프는 인터럽트를 확인하지 않으므로 SEPARATE_THREAD로 둬야 제한 시간에 바로 실패한다.
   */
  @Test
  @Timeout(value = 10, unit = TimeUnit.SECONDS, threadMode = Timeout.ThreadMode.SEPARATE_THREAD)
  void adversarialInputsAtContentLimitFinishQuickly() {
    assertThat(WikiLineDiff.between("a\n".repeat(100_000), "b\n".repeat(100_000)))
        .isEqualTo(new WikiLineDiff(MAX_LINE_COUNT, MAX_LINE_COUNT));

    List<String> distinct = new ArrayList<>(IntStream.range(0, 33_333)
        .mapToObj(i -> String.format("%05d", i))
        .toList());
    String sorted = String.join("\n", distinct);
    Collections.shuffle(distinct, new Random(42));
    String shuffled = String.join("\n", distinct);
    assertThat(WikiLineDiff.between(sorted, shuffled))
        .isEqualTo(new WikiLineDiff(MAX_LINE_COUNT, MAX_LINE_COUNT));
  }

  /**
   * 무작위 편집(블록 삽입/삭제/교체/이동)과 독립 무작위 쌍을 LCS DP와 비교한다.
   * 실제 두 값이 모두 999 이하이면 정확해야 하고, 그 밖에는 0..999 범위, 큰 쪽 999, 작은 쪽은 실제 값 이하여야 한다.
   */
  @Test
  void matchesLcsOracleWhenBothCountsAreWithinCapAndStaysWithinBoundsOtherwise() {
    Random random = new Random(20261121);
    int exactCases = 0;
    int cappedCases = 0;
    for (int iteration = 0; iteration < 400; iteration++) {
      boolean large = iteration % 10 == 0;
      int alphabet = 1 + random.nextInt(large ? 2000 : 6);
      List<String> previous = randomLines(random, random.nextInt(large ? 2500 : 40), alphabet);
      List<String> current = random.nextInt(4) == 0
          ? randomLines(random, random.nextInt(large ? 2500 : 40), alphabet)
          : randomlyEdited(random, previous, alphabet, large);

      int lcs = lcsLength(previous, current);
      int expectedAdded = current.size() - lcs;
      int expectedRemoved = previous.size() - lcs;
      WikiLineDiff diff = WikiLineDiff.between(String.join("\n", previous), String.join("\n", current));

      assertThat(diff.addedLineCount()).isBetween(0, MAX_LINE_COUNT);
      assertThat(diff.removedLineCount()).isBetween(0, MAX_LINE_COUNT);
      if (expectedAdded <= MAX_LINE_COUNT && expectedRemoved <= MAX_LINE_COUNT) {
        assertThat(diff).isEqualTo(new WikiLineDiff(expectedAdded, expectedRemoved));
        exactCases++;
      } else {
        assertThat(Math.max(diff.addedLineCount(), diff.removedLineCount())).isEqualTo(MAX_LINE_COUNT);
        assertThat(diff.addedLineCount()).isLessThanOrEqualTo(Math.min(expectedAdded, MAX_LINE_COUNT));
        assertThat(diff.removedLineCount()).isLessThanOrEqualTo(Math.min(expectedRemoved, MAX_LINE_COUNT));
        cappedCases++;
      }
    }
    assertThat(exactCases).isGreaterThan(300);
    assertThat(cappedCases).isPositive();
  }

  private static String lines(String prefix, int count) {
    StringBuilder builder = new StringBuilder();
    for (int i = 0; i < count; i++) {
      builder.append(prefix).append(i).append('\n');
    }
    return builder.toString();
  }

  private static List<String> randomLines(Random random, int count, int alphabet) {
    List<String> lines = new ArrayList<>(count);
    for (int i = 0; i < count; i++) {
      lines.add("L" + random.nextInt(alphabet));
    }
    return lines;
  }

  private static List<String> randomlyEdited(Random random, List<String> original, int alphabet,
      boolean large) {
    List<String> lines = new ArrayList<>(original);
    int edits = random.nextInt(large ? 30 : 5);
    int maxBlock = large ? 120 : 4;
    for (int edit = 0; edit < edits; edit++) {
      int position = random.nextInt(lines.size() + 1);
      int length = Math.min(1 + random.nextInt(maxBlock), lines.size() - position);
      switch (random.nextInt(4)) {
        case 0 -> lines.addAll(position, randomLines(random, 1 + random.nextInt(maxBlock), alphabet));
        case 1 -> lines.subList(position, position + length).clear();
        case 2 -> {
          lines.subList(position, position + length).clear();
          lines.addAll(position, randomLines(random, 1 + random.nextInt(maxBlock), alphabet));
        }
        default -> {
          List<String> moved = new ArrayList<>(lines.subList(position, position + length));
          lines.subList(position, position + length).clear();
          lines.addAll(random.nextInt(lines.size() + 1), moved);
        }
      }
    }
    return lines;
  }

  private static int lcsLength(List<String> a, List<String> b) {
    int[] previousRow = new int[b.size() + 1];
    int[] currentRow = new int[b.size() + 1];
    for (int i = 1; i <= a.size(); i++) {
      for (int j = 1; j <= b.size(); j++) {
        currentRow[j] = a.get(i - 1).equals(b.get(j - 1))
            ? previousRow[j - 1] + 1
            : Math.max(previousRow[j], currentRow[j - 1]);
      }
      int[] swap = previousRow;
      previousRow = currentRow;
      currentRow = swap;
    }
    return previousRow[b.size()];
  }
}
