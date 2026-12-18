// Generated from openapi.json by scripts/GenerateApi.java. Do not edit.
package io.joshuasalcedo.wikijs.api;

import com.fasterxml.jackson.annotation.JsonValue;
import io.joshuasalcedo.wikijs.api.model.SchedulerJob;
import io.joshuasalcedo.wikijs.api.model.SchedulerTask;
import io.joshuasalcedo.wikijs.api.model.SchedulerUpcomingJob;
import io.joshuasalcedo.wikijs.client.ApiRequest;
import io.joshuasalcedo.wikijs.client.ResponseHandler;
import io.joshuasalcedo.wikijs.client.WikiJsClient;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import tools.jackson.core.type.TypeReference;

public final class SchedulerApi {

    private final WikiJsClient client;

    SchedulerApi(WikiJsClient client) {
        this.client = client;
    }

    /// List the cron schedule
    ///
    /// `GET /_api/scheduler/schedule`
    ///
    /// The tasks the scheduler runs automatically. These are definitions, not executions — the jobs they produce show up under upcoming and then in the history.
    ///
    /// **Required Permissions:** `manage:system`
    ///
    /// @param handler handler for this request, may be null
    public CompletableFuture<List<SchedulerTask>> getSchedulerSchedule(
            ResponseHandler<List<SchedulerTask>> handler) {
        return client.call(ApiRequest.of("GET", "/_api/scheduler/schedule"),
                new TypeReference<>() {
                }, handler);
    }

    /// Run a scheduled task now
    ///
    /// `POST /_api/scheduler/schedule/{scheduleId}/run`
    ///
    /// Queues the task immediately, without waiting for its cron expression and without disturbing the planned iterations. The run is recorded in the history like any other job.
    ///
    /// **Required Permissions:** `manage:system`
    ///
    /// @param handler handler for this request, may be null
    public CompletableFuture<PostSchedulerScheduleRunResponse> postSchedulerScheduleRun(
            UUID scheduleId,
            ResponseHandler<PostSchedulerScheduleRunResponse> handler) {
        return client.call(ApiRequest.of("POST", "/_api/scheduler/schedule/{scheduleId}/run")
                        .path("scheduleId", scheduleId),
                new TypeReference<>() {
                }, handler);
    }

    /// List the pending job queue
    ///
    /// `GET /_api/scheduler/upcoming`
    ///
    /// Jobs waiting to be picked up, soonest first. A job with no `waitUntil` is eligible immediately.
    ///
    /// **Required Permissions:** `manage:system`
    ///
    /// @param handler handler for this request, may be null
    public CompletableFuture<List<SchedulerUpcomingJob>> getSchedulerUpcoming(
            ResponseHandler<List<SchedulerUpcomingJob>> handler) {
        return client.call(ApiRequest.of("GET", "/_api/scheduler/upcoming"),
                new TypeReference<>() {
                }, handler);
    }

    /// Cancel a pending job
    ///
    /// `DELETE /_api/scheduler/upcoming/{jobId}`
    ///
    /// Removes the job from the queue. A job that an instance has already picked up cannot be cancelled and answers 404, as it is no longer pending.
    ///
    /// **Required Permissions:** `manage:system`
    ///
    /// @param handler handler for this request, may be null
    public CompletableFuture<Void> deleteSchedulerUpcomingByJobId(
            UUID jobId,
            ResponseHandler<Void> handler) {
        return client.call(ApiRequest.of("DELETE", "/_api/scheduler/upcoming/{jobId}")
                        .path("jobId", jobId),
                new TypeReference<>() {
                }, handler);
    }

    /// List job execution history
    ///
    /// `GET /_api/scheduler/jobs`
    ///
    /// Past and running jobs, most recently started first. Older entries are purged by the `cleanJobHistory` task.
    ///
    /// **Required Permissions:** `manage:system`
    ///
    /// @param states Optional, may be null. Keep only jobs in these states. All states when omitted.
    /// @param limit Optional, may be null.
    /// @param handler handler for this request, may be null
    public CompletableFuture<GetSchedulerJobsResponse> getSchedulerJobs(
            List<GetSchedulerJobsStatesItem> states,
            Long limit,
            ResponseHandler<GetSchedulerJobsResponse> handler) {
        return client.call(ApiRequest.of("GET", "/_api/scheduler/jobs")
                        .query("states", states)
                        .query("limit", limit),
                new TypeReference<>() {
                }, handler);
    }

    /// Run a past job again
    ///
    /// `POST /_api/scheduler/jobs/{jobId}/retry`
    ///
    /// Queues a new job with the same task and payload. The original history entry is left as it is, and the new run is recorded separately with a full retry budget.
    ///
    /// **Required Permissions:** `manage:system`
    ///
    /// @param handler handler for this request, may be null
    public CompletableFuture<PostSchedulerJobsRetryResponse> postSchedulerJobsRetry(
            UUID jobId,
            ResponseHandler<PostSchedulerJobsRetryResponse> handler) {
        return client.call(ApiRequest.of("POST", "/_api/scheduler/jobs/{jobId}/retry")
                        .path("jobId", jobId),
                new TypeReference<>() {
                }, handler);
    }

    /// Task queued successfully
    ///
    /// @param id The ID of the queued job.
    public record PostSchedulerScheduleRunResponse(
            Boolean ok,
            String message,
            UUID id
    ) {
    }

    public enum GetSchedulerJobsStatesItem {
        ACTIVE("active"),
        COMPLETED("completed"),
        FAILED("failed"),
        INTERRUPTED("interrupted");

        private final String value;

        GetSchedulerJobsStatesItem(String value) {
            this.value = value;
        }

        @JsonValue
        public String value() {
            return value;
        }

        @Override
        public String toString() {
            return value;
        }
    }

    /// List of jobs
    ///
    /// @param total How many jobs match the requested states, which can exceed the number returned.
    public record GetSchedulerJobsResponse(
            Long total,
            Long limit,
            List<SchedulerJob> jobs
    ) {
    }

    /// Job queued successfully
    ///
    /// @param id The ID of the newly queued job, not the one it was created from.
    public record PostSchedulerJobsRetryResponse(
            Boolean ok,
            String message,
            UUID id
    ) {
    }
}
