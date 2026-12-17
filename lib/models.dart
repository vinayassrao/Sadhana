import 'schema.dart';

class SubTask
{
  final String id;
  final String title;

  const SubTask(this.id, this.title);

  static SubTask? fromJson(Object? raw)
  {
    if (raw is! Map<String, dynamic>)
    {
      return null;
    }
    final id = raw['id'];
    final title = raw['title'];
    if (id is! String || id.isEmpty || title is! String)
    {
      return null;
    }
    final clean = sanitizeTitle(title);
    if (clean == null)
    {
      return null;
    }
    return SubTask(id, clean);
  }

  Map<String, dynamic> toJson()
  {
    return <String, dynamic>
    {
      'id': id,
      'title': title,
    };
  }
}

class PlanItem
{
  final String id;
  final String time;
  final String title;
  final String detail;
  final bool sacred;
  final bool custom;
  final List<SubTask>? subs;

  const PlanItem(
  {
    required this.id,
    required this.time,
    required this.title,
    this.detail = '',
    this.sacred = false,
    this.custom = false,
    this.subs,
  });

  Map<String, dynamic> toJson()
  {
    final subList = subs;
    final out = <String, dynamic>
    {
      'id': id,
      'time': time,
      'title': title,
      'sacred': sacred,
      'custom': custom,
    };
    if (subList != null)
    {
      out['subs'] = subList.map((s) => s.toJson()).toList();
    }
    return out;
  }
}

class DayMeta
{
  bool fasting;
  bool contest;
  bool sankashti;

  DayMeta(
  {
    this.fasting = false,
    this.contest = false,
    this.sankashti = false,
  });

  bool get isEmpty => !fasting && !contest && !sankashti;

  static DayMeta fromJson(Object? raw)
  {
    if (raw is! Map<String, dynamic>)
    {
      return DayMeta();
    }
    return DayMeta(
      fasting: raw['fasting'] == true,
      contest: raw['contest'] == true,
      sankashti: raw['sankashti'] == true,
    );
  }

  Map<String, dynamic> toJson()
  {
    return <String, dynamic>
    {
      'fasting': fasting,
      'contest': contest,
      'sankashti': sankashti,
    };
  }
}

class CustomEntry
{
  final String id;
  final String title;
  final bool isList;
  final List<SubTask> subs;

  CustomEntry(
  {
    required this.id,
    required this.title,
    this.isList = false,
    List<SubTask>? subs,
  }) : subs = subs ?? <SubTask>[];

  static CustomEntry? fromJson(Object? raw)
  {
    if (raw is! Map<String, dynamic>)
    {
      return null;
    }
    final id = raw['id'];
    final title = raw['title'];
    if (id is! String || id.isEmpty || title is! String)
    {
      return null;
    }
    final clean = sanitizeTitle(title);
    if (clean == null)
    {
      return null;
    }
    final parsedSubs = <SubTask>[];
    final rawSubs = raw['subs'];
    if (rawSubs is List)
    {
      for (final entry in rawSubs)
      {
        final sub = SubTask.fromJson(entry);
        if (sub != null)
        {
          parsedSubs.add(sub);
        }
      }
    }
    return CustomEntry(
      id: id,
      title: clean,
      isList: raw['isList'] == true,
      subs: parsedSubs,
    );
  }

  Map<String, dynamic> toJson()
  {
    return <String, dynamic>
    {
      'id': id,
      'title': title,
      'isList': isList,
      'subs': subs.map((s) => s.toJson()).toList(),
    };
  }
}
