package com.jimbo.fit.data.importer

/**
 * DEVELOPMENT ONLY. Not the user's real routine.
 * A clearly labelled sample so the import flow can be exercised before the
 * user supplies their actual schema. Do not treat this as training advice.
 * This default includes a cardio day to demonstrate timed exercise support.
 */
object SamplePlanFixture {
    const val JSON = """
{
  "schemaVersion": 2,
  "planName": "Kini's Workout",
  "days": [
    {
      "dayId": "day-arms-back",
      "name": "Arms + Back",
      "order": 1,
      "exercises": [
        {
          "exerciseId": "preacher-curl",
          "name": "Preacher Curl",
          "order": 1,
          "sets": 3,
          "repRange": { "min": 10, "max": 12 },
          "targetWeightLb": null,
          "notes": null
        },
        {
          "exerciseId": "barbell-curl",
          "name": "Barbell Curl",
          "order": 2,
          "sets": 3,
          "repRange": { "min": 10, "max": 12 },
          "targetWeightLb": null,
          "notes": null
        },
        {
          "exerciseId": "dumbbell-curl",
          "name": "Dumbbell Curl",
          "order": 3,
          "sets": 3,
          "repRange": { "min": 10, "max": 12 },
          "targetWeightLb": null,
          "notes": null
        },
        {
          "exerciseId": "cable-curl",
          "name": "Cable Curl",
          "order": 4,
          "sets": 3,
          "repRange": { "min": 10, "max": 12 },
          "targetWeightLb": null,
          "notes": null
        },
        {
          "exerciseId": "bench-supported-biceps-curl",
          "name": "Bench-Supported Biceps Curl",
          "order": 5,
          "sets": 3,
          "repRange": { "min": 10, "max": 12 },
          "targetWeightLb": null,
          "notes": "Notebook also appears to mention a bench-supported cable variation; exact wording is unclear."
        },
        {
          "exerciseId": "triceps-pushdown",
          "name": "Triceps Pushdown",
          "order": 6,
          "sets": 3,
          "repRange": { "min": 10, "max": 12 },
          "targetWeightLb": null,
          "notes": "Bar or rope; lateral-head emphasis noted in notebook."
        },
        {
          "exerciseId": "overhead-dumbbell-triceps-extension",
          "name": "Overhead Dumbbell Triceps Extension",
          "order": 7,
          "sets": 3,
          "repRange": { "min": 10, "max": 12 },
          "targetWeightLb": null,
          "notes": "Long-head emphasis noted in notebook."
        },
        {
          "exerciseId": "dumbbell-skull-crusher",
          "name": "Dumbbell Skull Crusher",
          "order": 8,
          "sets": 3,
          "repRange": { "min": 10, "max": 12 },
          "targetWeightLb": null,
          "notes": null
        },
        {
          "exerciseId": "lat-pulldown",
          "name": "Lat Pulldown",
          "order": 9,
          "sets": 3,
          "repRange": { "min": 10, "max": 12 },
          "targetWeightLb": null,
          "notes": "Cable/machine."
        },
        {
          "exerciseId": "machine-row",
          "name": "Machine Row",
          "order": 10,
          "sets": 3,
          "repRange": { "min": 10, "max": 12 },
          "targetWeightLb": null,
          "notes": "Mid-back emphasis noted in notebook."
        },
        {
          "exerciseId": "t-bar-row",
          "name": "T-Bar Row",
          "order": 11,
          "sets": 3,
          "repRange": { "min": 10, "max": 12 },
          "targetWeightLb": null,
          "notes": null
        },
        {
          "exerciseId": "bent-over-row",
          "name": "Bent-Over Row",
          "order": 12,
          "sets": 3,
          "repRange": { "min": 10, "max": 12 },
          "targetWeightLb": null,
          "notes": null
        },
        {
          "exerciseId": "cable-row",
          "name": "Cable Row",
          "order": 13,
          "sets": 3,
          "repRange": { "min": 10, "max": 12 },
          "targetWeightLb": null,
          "notes": null
        }
      ]
    },
    {
      "dayId": "day-cardio",
      "name": "Cardio",
      "order": 6,
      "exercises": [
        {
          "exerciseId": "incline-treadmill-walk",
          "name": "Incline Treadmill Walk",
          "order": 1,
          "sets": 1,
          "targetDurationSeconds": 1200,
          "notes": "20 min incline walk"
        },
        {
          "exerciseId": "stationary-bike",
          "name": "Stationary Bike",
          "order": 2,
          "sets": 1,
          "targetDurationSeconds": 900,
          "notes": "15 min zone 2"
        }
      ]
    },
    {
      "dayId": "day-chest-shoulders",
      "name": "Chest + Shoulders",
      "order": 3,
      "exercises": [
        {
          "exerciseId": "flat-bench-press",
          "name": "Flat Bench Press",
          "order": 1,
          "sets": 3,
          "repRange": { "min": 10, "max": 12 },
          "targetWeightLb": null,
          "notes": null
        },
        {
          "exerciseId": "incline-bench-press",
          "name": "Incline Bench Press",
          "order": 2,
          "sets": 3,
          "repRange": { "min": 10, "max": 12 },
          "targetWeightLb": null,
          "notes": "Machine or dumbbell."
        },
        {
          "exerciseId": "machine-fly",
          "name": "Machine Fly",
          "order": 3,
          "sets": 3,
          "repRange": { "min": 10, "max": 12 },
          "targetWeightLb": null,
          "notes": null
        },
        {
          "exerciseId": "front-raise",
          "name": "Front Raise",
          "order": 4,
          "sets": 3,
          "repRange": { "min": 10, "max": 12 },
          "targetWeightLb": null,
          "notes": null
        },
        {
          "exerciseId": "lateral-raise",
          "name": "Lateral Raise",
          "order": 5,
          "sets": 3,
          "repRange": { "min": 10, "max": 12 },
          "targetWeightLb": null,
          "notes": "Cable or dumbbell."
        },
        {
          "exerciseId": "rear-delt-fly",
          "name": "Rear Delt Fly",
          "order": 6,
          "sets": 3,
          "repRange": { "min": 10, "max": 12 },
          "targetWeightLb": null,
          "notes": "Free weight or machine."
        },
        {
          "exerciseId": "shoulder-press",
          "name": "Shoulder Press",
          "order": 7,
          "sets": 3,
          "repRange": { "min": 10, "max": 12 },
          "targetWeightLb": null,
          "notes": "Machine."
        }
      ]
    },
    {
      "dayId": "day-legs",
      "name": "Legs",
      "order": 4,
      "exercises": [
        {
          "exerciseId": "squat",
          "name": "Squat",
          "order": 1,
          "sets": 3,
          "repRange": { "min": 10, "max": 12 },
          "targetWeightLb": null,
          "notes": null
        },
        {
          "exerciseId": "leg-extension",
          "name": "Leg Extension",
          "order": 2,
          "sets": 3,
          "repRange": { "min": 10, "max": 12 },
          "targetWeightLb": null,
          "notes": null
        },
        {
          "exerciseId": "hamstring-curl",
          "name": "Hamstring Curl",
          "order": 3,
          "sets": 3,
          "repRange": { "min": 10, "max": 12 },
          "targetWeightLb": null,
          "notes": null
        },
        {
          "exerciseId": "romanian-deadlift",
          "name": "Romanian Deadlift",
          "order": 4,
          "sets": 3,
          "repRange": { "min": 10, "max": 12 },
          "targetWeightLb": null,
          "notes": "RDL."
        },
        {
          "exerciseId": "leg-press",
          "name": "Leg Press",
          "order": 5,
          "sets": 3,
          "repRange": { "min": 10, "max": 12 },
          "targetWeightLb": null,
          "notes": null
        },
        {
          "exerciseId": "weighted-lunges",
          "name": "Weighted Lunges",
          "order": 6,
          "sets": 3,
          "repRange": { "min": 10, "max": 12 },
          "targetWeightLb": null,
          "notes": null
        },
        {
          "exerciseId": "bulgarian-split-squat",
          "name": "Bulgarian Split Squat",
          "order": 7,
          "sets": 3,
          "repRange": { "min": 10, "max": 12 },
          "targetWeightLb": null,
          "notes": null
        },
        {
          "exerciseId": "calf-tibialis-exercise",
          "name": "Calf / Tibialis Exercise",
          "order": 8,
          "sets": 3,
          "repRange": { "min": 10, "max": 12 },
          "targetWeightLb": null,
          "notes": "Notebook wording appears to say 'Calf, Tibia'; exact exercise names are not specified."
        }
      ]
    },
    {
      "dayId": "day-abs-unscheduled",
      "name": "Abs (Unscheduled)",
      "order": 5,
      "exercises": [
        {
          "exerciseId": "crunches",
          "name": "Crunches",
          "order": 1,
          "sets": 3,
          "repRange": { "min": 10, "max": 12 },
          "targetWeightLb": null,
          "notes": "Notebook wording may say heel-touch crunches; handwriting is unclear."
        },
        {
          "exerciseId": "hanging-leg-raises",
          "name": "Hanging Leg Raises",
          "order": 2,
          "sets": 3,
          "repRange": { "min": 10, "max": 12 },
          "targetWeightLb": null,
          "notes": null
        },
        {
          "exerciseId": "v-sit",
          "name": "V-Sit",
          "order": 3,
          "sets": 3,
          "repRange": { "min": 10, "max": 12 },
          "targetWeightLb": null,
          "notes": null
        },
        {
          "exerciseId": "russian-twist",
          "name": "Russian Twist",
          "order": 4,
          "sets": 3,
          "repRange": { "min": 10, "max": 12 },
          "targetWeightLb": null,
          "notes": null
        }
      ]
    }
  ]
}
"""
}
