package com.jimbo.fit.data.importer

/**
 * DEVELOPMENT ONLY. Not the user's real routine.
 * A clearly labelled sample so the import flow can be exercised before the
 * user supplies their actual schema. Do not treat this as training advice.
 */
object SamplePlanFixture {
    const val JSON = """
{
  "schemaVersion": 1,
  "planName": "SAMPLE - Full Body A",
  "days": [
    {
      "dayId": "sample-day-a",
      "name": "Workout A",
      "order": 1,
      "exercises": [
        {
          "exerciseId": "sample-bench",
          "name": "Barbell Bench Press",
          "order": 1,
          "sets": 3,
          "repRange": { "min": 8, "max": 12 },
          "targetWeightLb": 135,
          "notes": "Sample data only"
        },
        {
          "exerciseId": "sample-squat",
          "name": "Back Squat",
          "order": 2,
          "sets": 3,
          "repRange": { "min": 5, "max": 8 },
          "targetWeightLb": 185,
          "notes": null
        }
      ]
    }
  ]
}
"""
}
