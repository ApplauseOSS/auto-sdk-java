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

import com.applause.auto.exceptions.TestRailStatusException;
import com.applause.auto.reporting.params.ApplauseResultSubmission;
import com.applause.auto.util.autoapi.TestResultEndStatus;
import org.testng.Assert;
import org.testng.annotations.Test;

public class ReportingTestListenerTest {

  @Test
  public void statusExceptionSetsOverrideTest() {
    final ApplauseResultSubmission submission =
        ReportingTestListener.buildFailureSubmission(
            new TestRailStatusException("AU Issue", "IOS-8187", "Locator broke"));
    Assert.assertEquals(submission.getStatus(), TestResultEndStatus.FAILED);
    Assert.assertEquals(submission.getFailureReason(), "Locator broke");
    Assert.assertEquals(submission.getTestRailStatus(), "AU Issue");
    Assert.assertEquals(submission.getTestRailDefects(), "IOS-8187");
  }

  @Test
  public void causeIsIncludedInFailureReasonTest() {
    final ApplauseResultSubmission submission =
        ReportingTestListener.buildFailureSubmission(
            new TestRailStatusException(
                "AU Issue", null, "Locator broke", new IllegalStateException("missing")));
    Assert.assertEquals(
        submission.getFailureReason(), "Locator broke (caused by IllegalStateException: missing)");
    Assert.assertEquals(submission.getTestRailStatus(), "AU Issue");
    Assert.assertNull(submission.getTestRailDefects());
  }

  @Test
  public void wrappedStatusExceptionIsFoundTest() {
    final ApplauseResultSubmission submission =
        ReportingTestListener.buildFailureSubmission(
            new RuntimeException(new TestRailStatusException("AU Issue", "IOS-8187", "m")));
    Assert.assertEquals(submission.getTestRailStatus(), "AU Issue");
    Assert.assertEquals(submission.getTestRailDefects(), "IOS-8187");
  }

  @Test
  public void ordinaryFailureHasNoOverrideTest() {
    final ApplauseResultSubmission submission =
        ReportingTestListener.buildFailureSubmission(new AssertionError("expected true"));
    Assert.assertEquals(submission.getFailureReason(), "expected true");
    Assert.assertNull(submission.getTestRailStatus());
    Assert.assertNull(submission.getTestRailDefects());
  }

  @Test
  public void droppedStatusSetsNoOverrideTest() {
    final ApplauseResultSubmission submission =
        ReportingTestListener.buildFailureSubmission(
            new TestRailStatusException("a".repeat(101), "IOS-8187", "m"));
    Assert.assertNull(submission.getTestRailStatus());
    Assert.assertEquals(submission.getTestRailDefects(), "IOS-8187");
  }

  @Test
  public void nullThrowableDoesNotThrowTest() {
    final ApplauseResultSubmission submission = ReportingTestListener.buildFailureSubmission(null);
    Assert.assertEquals(submission.getStatus(), TestResultEndStatus.FAILED);
    Assert.assertNull(submission.getFailureReason());
    Assert.assertNull(submission.getTestRailStatus());
    Assert.assertNull(submission.getTestRailDefects());
  }
}
