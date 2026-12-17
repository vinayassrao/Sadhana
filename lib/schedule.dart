import 'models.dart';

class WeekdaySpec
{
  final String name;
  final bool defaultTemple;
  final String? specialSloka;
  final String daytimeTitle;
  final String daytimeDetail;
  final String workoutFocus;
  final String workoutDetail;
  final String udemySuggestion;
  final String eveningHanumanLabel;

  const WeekdaySpec(
  {
    required this.name,
    required this.defaultTemple,
    required this.specialSloka,
    required this.daytimeTitle,
    required this.daytimeDetail,
    required this.workoutFocus,
    required this.workoutDetail,
    required this.udemySuggestion,
    this.eveningHanumanLabel = 'Hanuman Chalisa',
  });
}

const String _jobDetail = 'Full-time workday';
const String _weekendDetail = 'Weekend build session';
const String _weekendUdemy =
    'Random Interest: Competitive Coding, Cybersecurity, Data Engineering, etc.';

const WeekdaySpec _mondaySpec = WeekdaySpec(
  name: 'Monday',
  defaultTemple: false,
  specialSloka: null,
  daytimeTitle: 'Job',
  daytimeDetail: _jobDetail,
  workoutFocus: 'Chest',
  workoutDetail: 'Pushups, dands, wide/decline pushups, dips',
  udemySuggestion: 'Suggested: Python',
);

// Keyed by DateTime.weekday (1 = Monday .. 7 = Sunday)
const Map<int, WeekdaySpec> _weekdaySpecs = <int, WeekdaySpec>
{
  DateTime.monday: _mondaySpec,
  DateTime.tuesday: WeekdaySpec(
    name: 'Tuesday',
    defaultTemple: false,
    specialSloka: null,
    daytimeTitle: 'Job',
    daytimeDetail: _jobDetail,
    workoutFocus: 'Back',
    workoutDetail: 'Pullups, wide-grip pullups, inverted rows, supermans',
    udemySuggestion: 'Suggested: System Design',
  ),
  DateTime.wednesday: WeekdaySpec(
    name: 'Wednesday',
    defaultTemple: false,
    specialSloka: 'Vishnu Sahasranamam Stotra',
    daytimeTitle: 'Job',
    daytimeDetail: _jobDetail,
    workoutFocus: 'Legs',
    workoutDetail: 'Squats, baithaks, lunges, calf raises, wall sits',
    udemySuggestion: 'Suggested: Python',
  ),
  DateTime.thursday: WeekdaySpec(
    name: 'Thursday',
    defaultTemple: false,
    specialSloka: 'Datta Mala Stotra',
    daytimeTitle: 'Job',
    daytimeDetail: _jobDetail,
    workoutFocus: 'Shoulders & Handstands',
    workoutDetail: 'Handstand holds, pike pushups, wall walks, shoulder taps',
    udemySuggestion: 'Suggested: System Design',
  ),
  DateTime.friday: WeekdaySpec(
    name: 'Friday',
    defaultTemple: true,
    specialSloka: 'Lalitha Sahasranama Stotra',
    daytimeTitle: 'Job',
    daytimeDetail: _jobDetail,
    workoutFocus: 'Arms',
    workoutDetail:
        'Close-grip chin-ups, diamond pushups, triceps dips, dead hangs',
    udemySuggestion: 'Suggested: Python',
  ),
  DateTime.saturday: WeekdaySpec(
    name: 'Saturday',
    defaultTemple: true,
    specialSloka: 'Karthavirya Arjuna Stotra',
    daytimeTitle: 'Game from Scratch',
    daytimeDetail: _weekendDetail,
    workoutFocus: 'Abs & Core',
    workoutDetail:
        'Crunches, leg raises, planks, hollow-body holds, Russian twists',
    udemySuggestion: _weekendUdemy,
    eveningHanumanLabel: 'Hanuman Chalisa (11×)',
  ),
  DateTime.sunday: WeekdaySpec(
    name: 'Sunday',
    defaultTemple: false,
    specialSloka: null,
    daytimeTitle: 'Game from Scratch',
    daytimeDetail: _weekendDetail,
    workoutFocus: 'Full Body & Skill',
    workoutDetail:
        'Dands, handstand practice, pushups, pullups, squats & mobility',
    udemySuggestion: _weekendUdemy,
  ),
};

const List<String> codingPlatforms = <String>[
  'CodeChef',
  'Codeforces',
  'LeetCode',
  'GFG',
  'Code360',
];

WeekdaySpec specForDate(DateTime date)
{
  return _weekdaySpecs[date.weekday] ?? _mondaySpec;
}

List<PlanItem> buildPlan(
  DateTime date,
  DayMeta meta,
  List<CustomEntry> customEntries,
)
{
  final spec = specForDate(date);
  final needsTemple = spec.defaultTemple || meta.sankashti;
  final String templeReason;
  if (spec.defaultTemple && meta.sankashti)
  {
    templeReason = '${spec.name} & Sankashti';
  }
  else if (meta.sankashti)
  {
    templeReason = 'Sankashti';
  }
  else
  {
    templeReason = spec.name;
  }

  final items = <PlanItem>[
    const PlanItem(
      id: 'sandhya',
      time: 'Daily Must',
      title: 'Sandhyavandhane',
      detail: 'Daily spiritual practice',
      sacred: true,
    ),
    const PlanItem(
      id: 'slokas_am',
      time: 'Morning',
      title: 'Morning Slokas',
      sacred: true,
      subs: <SubTask>[
        SubTask('aditya', 'Aditya Hridayam (3×)'),
        SubTask('subrahmanya', 'Subrahmanya Mala Mantra Stotra'),
        SubTask('ganapathi_am', 'Ganapathi Atharvashirsha'),
      ],
    ),
  ];

  if (!meta.fasting)
  {
    items.add(
      const PlanItem(
        id: 'jog',
        time: 'Morning',
        title: '10km Jog',
        detail: 'Fixed morning run',
      ),
    );
  }

  items.add(
    PlanItem(
      id: 'daytime',
      time: 'Daytime',
      title: spec.daytimeTitle,
      detail: spec.daytimeDetail,
    ),
  );

  final special = spec.specialSloka;
  if (special != null)
  {
    items.add(
      PlanItem(
        id: 'special_sloka',
        time: 'Special Sloka',
        title: special,
        detail: '${spec.name} Special Sloka',
        sacred: true,
      ),
    );
  }

  if (needsTemple)
  {
    items.add(
      PlanItem(
        id: 'temple',
        time: 'Must Do',
        title: 'Temple Visit',
        detail: '$templeReason — Must do',
        sacred: true,
      ),
    );
  }

  if (!meta.fasting)
  {
    items.add(
      PlanItem(
        id: 'workout',
        time: 'Evening',
        title: '1.5 hr Workout — ${spec.workoutFocus}',
        detail: spec.workoutDetail,
      ),
    );
  }

  items.addAll(<PlanItem>[
    PlanItem(
      id: 'slokas_pm',
      time: 'Evening',
      title: 'Evening Slokas',
      sacred: true,
      subs: <SubTask>[
        const SubTask('ramaraksha', 'Rama Raksha Stotra'),
        const SubTask('ganapathi_pm', 'Ganapathi Atharvashirsha'),
        SubTask('hanuman', spec.eveningHanumanLabel),
      ],
    ),
    PlanItem(
      id: 'udemy',
      time: 'Night',
      title: '1 Udemy Section',
      detail: spec.udemySuggestion,
    ),
  ]);

  if (meta.contest)
  {
    items.add(
      const PlanItem(
        id: 'contest',
        time: 'Coding',
        title: 'Coding Contest',
        detail: 'Rated contest & upsolving',
      ),
    );
  }

  items.addAll(<PlanItem>[
    PlanItem(
      id: 'coding',
      time: 'Coding',
      title: 'Coding Platforms',
      subs: <SubTask>[
        for (final p in codingPlatforms) SubTask('code_$p', p),
      ],
    ),
    const PlanItem(
      id: 'journal',
      time: 'Night',
      title: 'Journal',
      detail: 'Daily reflection & log',
    ),
  ]);

  for (final entry in customEntries)
  {
    items.add(
      PlanItem(
        id: entry.id,
        time: entry.isList ? 'My List' : 'My Task',
        title: entry.title,
        custom: true,
        subs: entry.isList ? List<SubTask>.unmodifiable(entry.subs) : null,
      ),
    );
  }

  return items;
}

// Counts leaf tasks only so group headers are not double-counted with sub-items
(int, int) countProgress(List<PlanItem> plan, Set<String> done)
{
  var completed = 0;
  var total = 0;
  for (final item in plan)
  {
    final subs = item.subs;
    if (subs == null)
    {
      total += 1;
      if (done.contains(item.id))
      {
        completed += 1;
      }
    }
    else
    {
      for (final sub in subs)
      {
        total += 1;
        if (done.contains(sub.id))
        {
          completed += 1;
        }
      }
    }
  }
  return (completed, total);
}
