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
package com.applause.auto.exceptions;

import org.testng.Assert;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

public class TestRailStatusExceptionTest {

  @Test
  public void threeArgConstructorTest() {
    final var exception = new TestRailStatusException("AU Issue", "IOS-8187", "Locator broke");
    Assert.assertEquals(exception.getTestRailStatus(), "AU Issue");
    Assert.assertEquals(exception.getDefects(), "IOS-8187");
    Assert.assertEquals(exception.getMessage(), "Locator broke");
    Assert.assertNull(exception.getCause());
  }

  @Test
  public void fourArgConstructorIncludesCauseInMessageTest() {
    final var cause = new IllegalStateException("element missing");
    final var exception =
        new TestRailStatusException("AU Issue", "IOS-8187", "Locator broke", cause);
    Assert.assertSame(exception.getCause(), cause);
    Assert.assertEquals(
        exception.getMessage(), "Locator broke (caused by IllegalStateException: element missing)");
  }

  @Test
  public void nullCauseKeepsMessageTest() {
    final var exception = new TestRailStatusException("AU Issue", null, "Locator broke", null);
    Assert.assertEquals(exception.getMessage(), "Locator broke");
  }

  @Test(dataProvider = "blankStatuses", expectedExceptions = IllegalArgumentException.class)
  public void blankStatusThrowsTest(final String status) {
    new TestRailStatusException(status, "IOS-8187", "Locator broke");
  }

  @DataProvider
  public Object[][] blankStatuses() {
    return new Object[][] {{null}, {""}, {"   "}};
  }

  @Test
  public void valuesAreTrimmedTest() {
    final var exception = new TestRailStatusException("  AU Issue ", " IOS-8187 ", "Locator broke");
    Assert.assertEquals(exception.getTestRailStatus(), "AU Issue");
    Assert.assertEquals(exception.getDefects(), "IOS-8187");
  }

  @Test
  public void blankDefectsBecomeNullTest() {
    Assert.assertNull(new TestRailStatusException("AU Issue", null, "m").getDefects());
    Assert.assertNull(new TestRailStatusException("AU Issue", "   ", "m").getDefects());
  }

  @Test
  public void overLongStatusIsDroppedTest() {
    final var exception = new TestRailStatusException("a".repeat(101), "IOS-8187", "Locator broke");
    Assert.assertNull(exception.getTestRailStatus());
    Assert.assertEquals(exception.getDefects(), "IOS-8187");
    Assert.assertEquals(exception.getMessage(), "Locator broke");
  }

  @Test
  public void maxLengthStatusIsKeptTest() {
    final String status = "a".repeat(100);
    Assert.assertEquals(new TestRailStatusException(status, null, "m").getTestRailStatus(), status);
  }

  @Test
  public void overLongDefectsAreDroppedTest() {
    final var exception = new TestRailStatusException("AU Issue", "A".repeat(501), "m");
    Assert.assertNull(exception.getDefects());
    Assert.assertEquals(exception.getTestRailStatus(), "AU Issue");
  }

  @Test
  public void maxLengthDefectsAreKeptTest() {
    final String defects = "A".repeat(500);
    Assert.assertEquals(
        new TestRailStatusException("AU Issue", defects, "m").getDefects(), defects);
  }

  @Test(dataProvider = "malformedDefects")
  public void malformedDefectsAreDroppedTest(final String defects) {
    final var exception = new TestRailStatusException("AU Issue", defects, "m");
    Assert.assertNull(exception.getDefects());
    Assert.assertEquals(exception.getTestRailStatus(), "AU Issue");
  }

  @DataProvider
  public Object[][] malformedDefects() {
    return new Object[][] {{"IOS 8187"}, {"A,,B"}, {"IOS-8187;x"}, {",A"}, {"A,"}};
  }

  @Test(dataProvider = "validDefects")
  public void validDefectsAreKeptTest(final String defects) {
    Assert.assertEquals(
        new TestRailStatusException("AU Issue", defects, "m").getDefects(), defects);
  }

  @DataProvider
  public Object[][] validDefects() {
    return new Object[][] {
      {"IOS-8187"}, {"IOS-8187, IOS-8190"}, {"IOS-8187,IOS-8190"}, {"a_b.c-1"}
    };
  }

  @Test
  public void findDirectTest() {
    final var exception = new TestRailStatusException("AU Issue", null, "m");
    Assert.assertSame(TestRailStatusException.find(exception).orElseThrow(), exception);
  }

  @Test
  public void findWrappedTest() {
    final var exception = new TestRailStatusException("AU Issue", null, "m");
    final var wrapper = new RuntimeException("outer", new IllegalStateException("mid", exception));
    Assert.assertSame(TestRailStatusException.find(wrapper).orElseThrow(), exception);
  }

  @Test
  public void findReturnsOutermostTest() {
    final var inner = new TestRailStatusException("Inner", null, "inner");
    final var outer = new TestRailStatusException("Outer", null, "outer", inner);
    Assert.assertSame(TestRailStatusException.find(outer).orElseThrow(), outer);
    Assert.assertSame(
        TestRailStatusException.find(new RuntimeException(outer)).orElseThrow(), outer);
  }

  @Test
  public void findNotPresentTest() {
    Assert.assertTrue(TestRailStatusException.find(null).isEmpty());
    Assert.assertTrue(
        TestRailStatusException.find(new RuntimeException(new IllegalStateException())).isEmpty());
  }

  @Test
  public void findHandlesCauseCycleTest() {
    final var first = new RuntimeException("first");
    final var second = new RuntimeException("second", first);
    first.initCause(second);
    Assert.assertTrue(TestRailStatusException.find(first).isEmpty());
  }

  @Test
  public void subclassIsFoundTest() {
    final class AutomationIssueException extends TestRailStatusException {
      AutomationIssueException(final String message) {
        super("AU Issue", "IOS-8187", message);
      }
    }
    final var exception = new AutomationIssueException("m");
    Assert.assertSame(TestRailStatusException.find(exception).orElseThrow(), exception);
  }
}
