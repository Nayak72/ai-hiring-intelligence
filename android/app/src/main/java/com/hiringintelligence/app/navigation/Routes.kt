package com.hiringintelligence.app.navigation

/**
 * Sealed class defining all route strings for the app's navigation.
 * Organized into Auth, Recruiter, and Applicant graphs.
 */
sealed class Routes(val route: String) {

    // ─── Auth Graph ───────────────────────────────────────
    object AuthGraph : Routes("auth_graph")
    object Login : Routes("login")
    object Register : Routes("register")

    // ─── Recruiter Graph ──────────────────────────────────
    object RecruiterGraph : Routes("recruiter_graph")
    object JobList : Routes("job_list")
    object CreateJob : Routes("create_job")
    object EditJob : Routes("edit_job/{jobId}") {
        fun createRoute(jobId: String) = "edit_job/$jobId"
    }
    object RecruiterJobDetail : Routes("job_detail/{jobId}") {
        fun createRoute(jobId: String) = "job_detail/$jobId"
    }
    object CandidateDetail : Routes("candidate_detail/{applicationId}/{jobId}") {
        fun createRoute(applicationId: String, jobId: String) = "candidate_detail/$applicationId/$jobId"
    }
    object Analytics : Routes("analytics")
    object RecruiterProfile : Routes("recruiter_profile")

    // ─── Applicant Graph ──────────────────────────────────
    object ApplicantGraph : Routes("applicant_graph")
    object JobBrowse : Routes("job_browse")
    object ApplicantJobDetail : Routes("job_detail_applicant/{jobId}") {
        fun createRoute(jobId: String) = "job_detail_applicant/$jobId"
    }
    object MyResume : Routes("my_resume")
    object MyApplications : Routes("my_applications")
    object ApplicantProfile : Routes("applicant_profile")
}
