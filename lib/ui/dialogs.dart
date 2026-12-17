import 'package:material_ui/material_ui.dart';

import '../schema.dart';

class NewCustomSpec
{
  final String title;
  final bool isList;

  const NewCustomSpec(this.title, {required this.isList});
}

class AddCustomDialog extends StatefulWidget
{
  const AddCustomDialog({super.key});

  @override
  State<AddCustomDialog> createState() => _AddCustomDialogState();
}

class _AddCustomDialogState extends State<AddCustomDialog>
{
  final TextEditingController _controller = TextEditingController();
  bool _isList = false;

  @override
  void dispose()
  {
    _controller.dispose();
    super.dispose();
  }

  void _submit()
  {
    final clean = sanitizeTitle(_controller.text);
    if (clean == null)
    {
      Navigator.pop(context);
      return;
    }
    Navigator.pop(context, NewCustomSpec(clean, isList: _isList));
  }

  @override
  Widget build(BuildContext context)
  {
    return AlertDialog(
      title: const Text('Add for this day'),
      content: Column(
        mainAxisSize: MainAxisSize.min,
        children: <Widget>[
          TextField(
            controller: _controller,
            autofocus: true,
            maxLength: StorageKeys.maxTitleLength,
            decoration: InputDecoration(
              labelText: _isList ? 'List name (e.g. Grocery)' : 'Task',
            ),
            onSubmitted: (_) => _submit(),
          ),
          const SizedBox(height: 12),
          SegmentedButton<bool>(
            segments: const <ButtonSegment<bool>>[
              ButtonSegment<bool>(value: false, label: Text('Task')),
              ButtonSegment<bool>(value: true, label: Text('List')),
            ],
            selected: <bool>{_isList},
            onSelectionChanged: (selection)
            {
              setState(()
              {
                _isList = selection.first;
              });
            },
          ),
        ],
      ),
      actions: <Widget>[
        TextButton(
          onPressed: () => Navigator.pop(context),
          child: const Text('Cancel'),
        ),
        FilledButton(
          onPressed: _submit,
          child: const Text('Add'),
        ),
      ],
    );
  }
}

class AddSubItemDialog extends StatefulWidget
{
  final String listTitle;

  const AddSubItemDialog({super.key, required this.listTitle});

  @override
  State<AddSubItemDialog> createState() => _AddSubItemDialogState();
}

class _AddSubItemDialogState extends State<AddSubItemDialog>
{
  final TextEditingController _controller = TextEditingController();

  @override
  void dispose()
  {
    _controller.dispose();
    super.dispose();
  }

  void _submit()
  {
    final clean = sanitizeTitle(_controller.text);
    Navigator.pop(context, clean);
  }

  @override
  Widget build(BuildContext context)
  {
    return AlertDialog(
      title: Text('Add to ${widget.listTitle}'),
      content: TextField(
        controller: _controller,
        autofocus: true,
        maxLength: StorageKeys.maxTitleLength,
        decoration: const InputDecoration(labelText: 'Item'),
        onSubmitted: (_) => _submit(),
      ),
      actions: <Widget>[
        TextButton(
          onPressed: () => Navigator.pop(context),
          child: const Text('Cancel'),
        ),
        FilledButton(
          onPressed: _submit,
          child: const Text('Add'),
        ),
      ],
    );
  }
}

enum ReminderAction
{
  toggle,
  changeTime,
  remove,
}

class EditReminderDialog extends StatelessWidget
{
  final String title;
  final ReminderSetting setting;

  const EditReminderDialog(
  {
    super.key,
    required this.title,
    required this.setting,
  });

  @override
  Widget build(BuildContext context)
  {
    final statusLabel = setting.enabled ? 'ON' : 'OFF';
    return AlertDialog(
      title: Text(title),
      content: Text('Alarm at ${setting.time} ($statusLabel)'),
      actions: <Widget>[
        TextButton(
          onPressed: () => Navigator.pop(context, ReminderAction.remove),
          child: const Text('Remove'),
        ),
        TextButton(
          onPressed: () => Navigator.pop(context, ReminderAction.changeTime),
          child: const Text('Change Time'),
        ),
        FilledButton(
          onPressed: () => Navigator.pop(context, ReminderAction.toggle),
          child: Text(setting.enabled ? 'Turn Off' : 'Turn On'),
        ),
      ],
    );
  }
}
