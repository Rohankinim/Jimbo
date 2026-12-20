package com.jimbo.fit.core.navigation

/** Non-bottom-bar routes added as features land. */
object AppRoute {
    const val PlanImport = "plan_import"
    const val PlanDetailPattern = "plan_detail/{planId}"

    fun planDetail(planId: String): String = "plan_detail/$planId"
}
