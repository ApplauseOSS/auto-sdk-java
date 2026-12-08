/*
 *
 * Copyright © 2026 Applause App Quality, Inc.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 *
 */
package com.applause.auto.testng.listeners;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.applause.auto.exceptions.TestRailStatusException;
import com.applause.auto.testrail.client.enums.TestResultStatus;
import org.testng.Assert;
import org.testng.ITestResult;
import org.testng.annotations.Test;

public class SuiteListenerTestRailUploaderTest {

  private static ITestResult result(final int status, final Throwable throwable) {
    final var testResult = mock(ITestResult.class);
    when(testResult.getStatus()).thenReturn(status);
    when(testResult.getThrowable()).thenReturn(throwable);
    return testResult;
  }

  @Test
  public void classificationWithStatusAndDefectsTest() {
    final var testResult =
        result(ITestResult.FAILURE, new TestRailStatusException("AU Issue", "IOS-8187", "m"));
    Assert.assertEquals(
        SuiteListenerTestRailUploader.buildClassificationComment(testResult),
        "## TESTRAIL CLASSIFICATION\nStatus: AU Issue\nDefects: IOS-8187\n\n\n");
  }

  @Test
  public void classificationWithStatusOnlyTest() {
    final var testResult =
        result(ITestResult.FAILURE, new TestRailStatusException("AU Issue", null, "m"));
    Assert.assertEquals(
        SuiteListenerTestRailUploader.buildClassificationComment(testResult),
        "## TESTRAIL CLASSIFICATION\nStatus: AU Issue\n\n\n");
  }

  @Test
  public void classificationFoundWhenWrappedTest() {
    final var testResult =
        result(
            ITestResult.FAILURE,
            new RuntimeException(new TestRailStatusException("AU Issue", "IOS-8187", "m")));
    Assert.assertTrue(
        SuiteListenerTestRailUploader.buildClassificationComment(testResult)
            .contains("Status: AU Issue"));
  }

  @Test
  public void noClassificationForOrdinaryFailureTest() {
    final var testResult = result(ITestResult.FAILURE, new AssertionError("expected true"));
    Assert.assertEquals(SuiteListenerTestRailUploader.buildClassificationComment(testResult), "");
  }

  @Test
  public void noClassificationWhenNothingWasKeptTest() {
    final var testResult =
        result(ITestResult.FAILURE, new TestRailStatusException("a".repeat(101), "IOS 8187", "m"));
    Assert.assertEquals(SuiteListenerTestRailUploader.buildClassificationComment(testResult), "");
  }

  @Test
  public void noClassificationForNonFailureTest() {
    final var exception = new TestRailStatusException("AU Issue", "IOS-8187", "m");
    Assert.assertEquals(
        SuiteListenerTestRailUploader.buildClassificationComment(
            result(ITestResult.SKIP, exception)),
        "");
    Assert.assertEquals(
        SuiteListenerTestRailUploader.buildClassificationComment(result(ITestResult.SUCCESS, null)),
        "");
  }

  @Test
  public void resultCommentIncludesClassificationAfterHeaderTest() {
    final var testResult =
        result(
            ITestResult.FAILURE,
            new TestRailStatusException("AU Issue", "IOS-8187", "Locator broke"));
    final String comment =
        SuiteListenerTestRailUploader.buildResultComment(testResult, TestResultStatus.FAILED, null);
    Assert.assertTrue(comment.startsWith("## Applause RunID: [unavailable]"));
    Assert.assertTrue(comment.indexOf("## TESTRAIL CLASSIFICATION") > 0);
    Assert.assertTrue(
        comment.indexOf("## TESTRAIL CLASSIFICATION") < comment.indexOf("## FAILURE REASON"));
  }
}
