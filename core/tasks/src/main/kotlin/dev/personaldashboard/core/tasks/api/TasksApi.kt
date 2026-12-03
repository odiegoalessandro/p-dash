package dev.personaldashboard.core.tasks.api

import dev.personaldashboard.core.tasks.TasksEndpoints
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query
import retrofit2.http.QueryMap

/**
 * Google Tasks v1 surface used by the integration. Uses the shared
 * Retrofit/OkHttp client, so the Authorization header is added by the network
 * module's interceptor and the account is whichever token is active.
 */
internal interface TasksApi {
    @GET(TasksEndpoints.TASK_LISTS_PATH)
    suspend fun taskLists(
        @Query("maxResults") maxResults: Int,
        @Query("pageToken") pageToken: String?,
    ): TaskListsResponse

    @GET(TasksEndpoints.TASK_LIST_PATH)
    suspend fun taskList(
        @Path(TasksEndpoints.TASK_LIST_ID_PARAM) taskListId: String,
    ): TaskListDto

    @POST(TasksEndpoints.TASK_LISTS_PATH)
    suspend fun insertTaskList(@Body body: TaskListWriteBody): TaskListDto

    @PATCH(TasksEndpoints.TASK_LIST_PATH)
    suspend fun patchTaskList(
        @Path(TasksEndpoints.TASK_LIST_ID_PARAM) taskListId: String,
        @Body body: TaskListWriteBody,
    ): TaskListDto

    @DELETE(TasksEndpoints.TASK_LIST_PATH)
    suspend fun deleteTaskList(
        @Path(TasksEndpoints.TASK_LIST_ID_PARAM) taskListId: String,
    )

    @GET(TasksEndpoints.TASKS_PATH)
    suspend fun tasks(
        @Path(TasksEndpoints.TASK_LIST_ID_PARAM) taskListId: String,
        @QueryMap query: Map<String, String>,
    ): TaskListResponse

    @GET(TasksEndpoints.TASK_PATH)
    suspend fun task(
        @Path(TasksEndpoints.TASK_LIST_ID_PARAM) taskListId: String,
        @Path(TasksEndpoints.TASK_ID_PARAM) taskId: String,
    ): TaskDto

    @POST(TasksEndpoints.TASKS_PATH)
    suspend fun insertTask(
        @Path(TasksEndpoints.TASK_LIST_ID_PARAM) taskListId: String,
        @Body body: TaskWriteBody,
    ): TaskDto

    /** Full replacement, used so clearing notes or a due date is deterministic. */
    @PUT(TasksEndpoints.TASK_PATH)
    suspend fun updateTask(
        @Path(TasksEndpoints.TASK_LIST_ID_PARAM) taskListId: String,
        @Path(TasksEndpoints.TASK_ID_PARAM) taskId: String,
        @Body body: TaskWriteBody,
    ): TaskDto

    @DELETE(TasksEndpoints.TASK_PATH)
    suspend fun deleteTask(
        @Path(TasksEndpoints.TASK_LIST_ID_PARAM) taskListId: String,
        @Path(TasksEndpoints.TASK_ID_PARAM) taskId: String,
    )
}
