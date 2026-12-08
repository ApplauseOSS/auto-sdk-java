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

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Pattern;
import javax.annotation.Nullable;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * Fails a test and asks the SDK to report a specific TestRail status, with an optional defect link,
 * instead of the default Failed status.
 *
 * <p>The test is still reported to Applause as FAILED, with all of its evidence. Only the status
 * sent to TestRail changes. The status is matched, ignoring case, against the name or label of the
 * result statuses configured in TestRail. If it isn't found, the result is reported to TestRail
 * with the usual Failed status and a warning is added to the TestRail comment.
 *
 * <pre>{@code
 * throw new TestRailStatusException("AU Issue", "IOS-8187", "Locator requires maintenance");
 * throw new TestRailStatusException("AU Issue", "IOS-8187", "Locator requires maintenance", e);
 * }</pre>
 *
 * <p>Customers may subclass this exception to give each status its own type.
 *
 * <p>Only the exception thrown out of the test method is inspected, so don't swallow it. A test
 * that catches {@code Exception} also needs to catch {@code AssertionError}, which isn't an {@code
 * Exception}, and rethrow this exception.
 *
 * <p>A failing soft assertion {@code assertAll()} throws an {@code AssertionError}, so a throw
 * placed after it never runs. Wrap the call and rethrow with the error as the cause. A passing
 * {@code assertAll()} is unaffected.
 *
 * <pre>{@code
 * try {
 *   softly.assertAll();
 * } catch (AssertionError e) {
 *   throw new TestRailStatusException("AU Issue", "IOS-8187", "Locator requires maintenance", e);
 * }
 * }</pre>
 */
public class TestRailStatusException extends RuntimeException {

  private static final Logger logger = LogManager.getLogger(TestRailStatusException.class);

  /** The longest TestRail status name or label that is sent. Keep in step with auto-api. */
  static final int MAX_STATUS_LENGTH = 100;

  /** The longest defects string that is sent. Keep in step with auto-api. */
  static final int MAX_DEFECTS_LENGTH = 500;

  // A comma-separated list of ticket ids, such as "IOS-8187, IOS-8190". Keep in step with auto-api.
  private static final Pattern DEFECTS_PATTERN =
      Pattern.compile("^[A-Za-z0-9_.\\-]+(\\s*,\\s*[A-Za-z0-9_.\\-]+)*$");

  /** The trimmed TestRail status name or label, or null if it was dropped */
  private final @Nullable String testRailStatus;

  /** The trimmed comma-separated defect ids, or null if there were none or they were dropped */
  private final @Nullable String defects;

  /**
   * When there's a status, optional defects and a message
   *
   * @param testRailStatus the name or label of the TestRail status to report. Must not be blank.
   *     Over {@value #MAX_STATUS_LENGTH} characters it is dropped with a warning.
   * @param defects a comma-separated list of defect ids, such as {@code IOS-8187}. May be null.
   *     Over {@value #MAX_DEFECTS_LENGTH} characters, or in another format, it is dropped with a
   *     warning.
   * @param message the detail message, which is reported as the failure reason
   * @throws IllegalArgumentException if the status is null or blank
   */
  public TestRailStatusException(
      final String testRailStatus, @Nullable final String defects, final String message) {
    super(message);
    this.testRailStatus = validateStatus(testRailStatus);
    this.defects = validateDefects(defects);
  }

  /**
   * When there's a status, optional defects, a message and a cause. The cause's type and message
   * are added to this exception's message, because only that message is reported as the failure
   * reason.
   *
   * @param testRailStatus the name or label of the TestRail status to report. Must not be blank.
   *     Over {@value #MAX_STATUS_LENGTH} characters it is dropped with a warning.
   * @param defects a comma-separated list of defect ids, such as {@code IOS-8187}. May be null.
   *     Over {@value #MAX_DEFECTS_LENGTH} characters, or in another format, it is dropped with a
   *     warning.
   * @param message the detail message, which is reported as the failure reason
   * @param cause the cause (which is saved for later retrieval by the {@link #getCause()} method).
   *     (A null value is permitted, and indicates that the cause is nonexistent or unknown.)
   * @throws IllegalArgumentException if the status is null or blank
   */
  public TestRailStatusException(
      final String testRailStatus,
      @Nullable final String defects,
      final String message,
      @Nullable final Throwable cause) {
    super(buildMessage(message, cause), cause);
    this.testRailStatus = validateStatus(testRailStatus);
    this.defects = validateDefects(defects);
  }

  /**
   * Gets the TestRail status to report
   *
   * @return the trimmed status, or null if the one given was too long and was dropped
   */
  public @Nullable String getTestRailStatus() {
    return testRailStatus;
  }

  /**
   * Gets the defects to report
   *
   * @return the trimmed defects, or null if there were none or they were dropped
   */
  public @Nullable String getDefects() {
    return defects;
  }

  /**
   * Finds the outermost TestRailStatusException in a throwable's cause chain
   *
   * @param throwable the throwable to search, which may be null
   * @return the outermost TestRailStatusException, or empty if there is none
   */
  public static Optional<TestRailStatusException> find(@Nullable final Throwable throwable) {
    final Set<Throwable> visited = Collections.newSetFromMap(new IdentityHashMap<>());
    Throwable current = throwable;
    while (current != null && visited.add(current)) {
      if (current instanceof TestRailStatusException statusException) {
        return Optional.of(statusException);
      }
      current = current.getCause();
    }
    return Optional.empty();
  }

  private static String buildMessage(final String message, @Nullable final Throwable cause) {
    if (cause == null) {
      return message;
    }
    return message
        + " (caused by "
        + cause.getClass().getSimpleName()
        + ": "
        + cause.getMessage()
        + ")";
  }

  private static @Nullable String validateStatus(@Nullable final String status) {
    if (status == null || status.isBlank()) {
      throw new IllegalArgumentException("A TestRail status is required");
    }
    final String trimmed = status.trim();
    if (trimmed.length() > MAX_STATUS_LENGTH) {
      logger.warn(
          "TestRail status is over {} characters and will be ignored, so the result is reported"
              + " with its default status.",
          MAX_STATUS_LENGTH);
      return null;
    }
    return trimmed;
  }

  private static @Nullable String validateDefects(@Nullable final String defects) {
    if (defects == null || defects.isBlank()) {
      return null;
    }
    final String trimmed = defects.trim();
    if (trimmed.length() > MAX_DEFECTS_LENGTH) {
      logger.warn(
          "TestRail defects are over {} characters and will be ignored.", MAX_DEFECTS_LENGTH);
      return null;
    }
    if (!DEFECTS_PATTERN.matcher(trimmed).matches()) {
      logger.warn(
          "TestRail defects '{}' are not a comma-separated list of ticket ids and will be"
              + " ignored.",
          trimmed);
      return null;
    }
    return trimmed;
  }
}
