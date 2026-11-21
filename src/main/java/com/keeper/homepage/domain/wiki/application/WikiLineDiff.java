package com.keeper.homepage.domain.wiki.application;

import com.github.difflib.DiffUtils;
import com.github.difflib.algorithm.DiffAlgorithmListener;
import com.github.difflib.algorithm.myers.MyersDiff;
import com.github.difflib.patch.AbstractDelta;
import com.github.difflib.patch.Patch;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 직전 리비전 대비 추가/삭제 줄 수(GitHub 식 "+12 −3"). content만 String.lines() 기준 줄 단위로 비교하고, 바뀐 줄은
 * 1 삭제 + 1 추가로 센다(git과 동일). 두 값 모두 {@link #MAX_LINE_COUNT}에서 포화한다: 999는 "999 이상".
 *
 * <p>최소 diff에서 removed = 이전 줄 수 − LCS, added = 새 줄 수 − LCS 이므로 항상
 * added − removed == 새 줄 수 − 이전 줄 수 이다. 이 성질로 Myers 탐색을 편집 거리 D ≤ 2·999 − |줄 수 차이| 에서
 * 끊는다(Myers는 O((N+M)·D)라 200,000자 상한에서도 전부 다른 줄이면 수십 초~수 분이 걸린다).
 * <ul>
 *   <li>두 실제 값이 모두 999 이하이면 D가 그 한도 안에 들어오므로 결과는 정확하다.</li>
 *   <li>탐색을 끊으면 큰 쪽(줄 수 차이의 부호로 정해짐)은 실제로 1000 이상이므로 999로 확정이다. 작은 쪽은 아래 두 하한 중
 *   큰 값(999 캡)으로 추정한다: (1) 멀티셋 하한 = 그 쪽 줄 수 − 양쪽 공통 줄 multiset 교집합 크기(줄 순서 재배치가
 *   없으면 LCS와 같아 정확하다), (2) 탐색 중단 자체가 보장하는 하한 = 1000 − |줄 수 차이|. 둘 다 하한이므로 추정값은
 *   실제 값을 넘지 않는다.</li>
 * </ul>
 */
public record WikiLineDiff(int addedLineCount, int removedLineCount) {

  public static final int MAX_LINE_COUNT = 999;

  public static WikiLineDiff between(String previousContent, String content) {
    List<String> source = previousContent.lines().toList();
    List<String> target = content.lines().toList();

    // 공통 앞/뒤 줄은 항상 어떤 LCS에 포함되므로 잘라내도 결과가 같다.
    int prefix = 0;
    int maxPrefix = Math.min(source.size(), target.size());
    while (prefix < maxPrefix && source.get(prefix).equals(target.get(prefix))) {
      prefix++;
    }
    int suffix = 0;
    int maxSuffix = maxPrefix - prefix;
    while (suffix < maxSuffix
        && source.get(source.size() - 1 - suffix).equals(target.get(target.size() - 1 - suffix))) {
      suffix++;
    }
    List<String> removedRange = source.subList(prefix, source.size() - suffix);
    List<String> addedRange = target.subList(prefix, target.size() - suffix);

    // 한쪽이 비면 순수 추가/삭제다.
    if (removedRange.isEmpty() || addedRange.isEmpty()) {
      return capped(addedRange.size(), removedRange.size());
    }

    int sizeDifference = addedRange.size() - removedRange.size();
    int maxEditDistance = 2 * MAX_LINE_COUNT - Math.abs(sizeDifference);
    if (maxEditDistance >= 0) {
      try {
        // 끝까지 돈 탐색은 D ≤ 2·999 − |차이| 이므로 큰 쪽 = (D + |차이|) / 2 ≤ 999, 캡이 필요 없다.
        return myersDiff(removedRange, addedRange, maxEditDistance);
      } catch (EditDistanceLimitExceededException ignored) {
        // 아래 추정으로 넘어간다.
      }
    }
    return estimateAfterAbandonedSearch(removedRange, addedRange, sizeDifference);
  }

  /**
   * DiffUtils의 기본 알고리즘은 전역으로 바꿀 수 있고 MyersDiffWithLinearSpace는 D마다 diffStep을 부르지 않으므로
   * MyersDiff를 직접 지정한다. MyersDiff(4.18 buildPath)는 각 편집 거리 d를 시작할 때 diffStep(d, max)를 한 번
   * 호출하므로, 거기서 예외를 던지면 D > maxEditDistance 인 탐색을 끊을 수 있다.
   */
  private static WikiLineDiff myersDiff(List<String> source, List<String> target,
      int maxEditDistance) {
    Patch<String> patch = DiffUtils.diff(source, target, new MyersDiff<>(),
        new EditDistanceLimit(maxEditDistance));
    int added = 0;
    int removed = 0;
    for (AbstractDelta<String> delta : patch.getDeltas()) {
      added += delta.getTarget().size();
      removed += delta.getSource().size();
    }
    return new WikiLineDiff(added, removed);
  }

  private static WikiLineDiff estimateAfterAbandonedSearch(List<String> source, List<String> target,
      int sizeDifference) {
    Map<String, Integer> sourceLineCounts = new HashMap<>();
    for (String line : source) {
      sourceLineCounts.merge(line, 1, Integer::sum);
    }
    int commonLineCount = 0;
    for (String line : target) {
      Integer remaining = sourceLineCounts.get(line);
      if (remaining != null && remaining > 0) {
        sourceLineCounts.put(line, remaining - 1);
        commonLineCount++;
      }
    }

    boolean addedIsLarger = sizeDifference >= 0;
    int smallerSideLineCount = addedIsLarger ? source.size() : target.size();
    int smallerSideEstimate = Math.min(MAX_LINE_COUNT, Math.max(
        smallerSideLineCount - commonLineCount,
        MAX_LINE_COUNT + 1 - Math.abs(sizeDifference)));
    return addedIsLarger
        ? new WikiLineDiff(MAX_LINE_COUNT, smallerSideEstimate)
        : new WikiLineDiff(smallerSideEstimate, MAX_LINE_COUNT);
  }

  private static WikiLineDiff capped(int added, int removed) {
    return new WikiLineDiff(Math.min(added, MAX_LINE_COUNT), Math.min(removed, MAX_LINE_COUNT));
  }

  private static final class EditDistanceLimit implements DiffAlgorithmListener {

    private final int maxEditDistance;

    private EditDistanceLimit(int maxEditDistance) {
      this.maxEditDistance = maxEditDistance;
    }

    @Override
    public void diffStart() {
    }

    @Override
    public void diffStep(int value, int max) {
      if (value > maxEditDistance) {
        throw new EditDistanceLimitExceededException();
      }
    }

    @Override
    public void diffEnd() {
    }
  }

  private static final class EditDistanceLimitExceededException extends RuntimeException {

    private EditDistanceLimitExceededException() {
      super(null, null, false, false);
    }
  }
}
