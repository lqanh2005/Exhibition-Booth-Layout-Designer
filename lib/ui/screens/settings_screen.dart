import 'package:flutter/material.dart';
import 'package:provider/provider.dart';

import '../../data/app_settings.dart';
import '../theme.dart';
import '../widgets.dart';

/// Preferences (saved on the device and restored after a restart) and the role switch.
class SettingsScreen extends StatelessWidget {
  const SettingsScreen({super.key});

  @override
  Widget build(BuildContext context) {
    final s = context.watch<AppSettings>();
    return Scaffold(
      appBar: gradientAppBar(context, 'Settings', subtitle: 'Saved on this device'),
      body: ListView(padding: const EdgeInsets.all(16), children: [
        SectionCard(title: 'Role', icon: Icons.badge, color: Palette.purple, children: [
          SegmentedButton<UserRole>(
            segments: const [
              ButtonSegment(value: UserRole.designer, icon: Icon(Icons.design_services), label: Text('Designer')),
              ButtonSegment(value: UserRole.installer, icon: Icon(Icons.construction), label: Text('Installer')),
            ],
            selected: {s.role},
            onSelectionChanged: (v) => s.setRole(v.first),
          ),
          Text(
            s.role == UserRole.designer
                ? 'Designer: create booths, edit the catalog and the layout, save versions.'
                : 'Installer: view the layout (read-only) and record installed equipment on the checklist.',
            style: const TextStyle(color: Palette.muted, fontSize: 13),
          ),
        ]),
        const SizedBox(height: 14),
        SectionCard(title: 'Layout checks', icon: Icons.rule, color: Palette.amber, children: [
          _Stepper(
            label: 'Minimum aisle width',
            value: s.minAisleCm,
            unit: 'cm',
            step: 10,
            min: 30,
            max: 300,
            onChanged: s.setMinAisleCm,
          ),
          const Text('Open gaps between two items narrower than this are shown as a warning.',
              style: TextStyle(color: Palette.muted, fontSize: 13)),
        ]),
        const SizedBox(height: 14),
        SectionCard(title: 'New booths', icon: Icons.grid_on, color: Palette.primary, children: [
          _Stepper(
            label: 'Default grid step',
            value: s.defaultGridCm,
            unit: 'cm',
            step: 10,
            min: 10,
            max: 200,
            onChanged: s.setDefaultGridCm,
          ),
        ]),
        const SizedBox(height: 14),
        SectionCard(title: 'Editor', icon: Icons.tune, color: Palette.teal, children: [
          SwitchListTile(
            contentPadding: EdgeInsets.zero,
            title: const Text('Show item names on the floor'),
            value: s.showItemLabels,
            onChanged: s.setShowItemLabels,
          ),
          SwitchListTile(
            contentPadding: EdgeInsets.zero,
            title: const Text('Vibrate on drop and errors'),
            value: s.haptics,
            onChanged: s.setHaptics,
          ),
        ]),
      ]),
    );
  }
}

class _Stepper extends StatelessWidget {
  const _Stepper({
    required this.label,
    required this.value,
    required this.unit,
    required this.step,
    required this.min,
    required this.max,
    required this.onChanged,
  });

  final String label;
  final int value;
  final String unit;
  final int step;
  final int min;
  final int max;
  final ValueChanged<int> onChanged;

  @override
  Widget build(BuildContext context) {
    return Row(children: [
      Expanded(child: Text(label, style: const TextStyle(fontSize: 15))),
      IconButton.filledTonal(
        tooltip: 'Decrease',
        onPressed: value - step >= min ? () => onChanged(value - step) : null,
        icon: const Icon(Icons.remove),
      ),
      SizedBox(
        width: 76,
        child: Text('$value $unit', textAlign: TextAlign.center, style: const TextStyle(fontSize: 16, fontWeight: FontWeight.bold)),
      ),
      IconButton.filledTonal(
        tooltip: 'Increase',
        onPressed: value + step <= max ? () => onChanged(value + step) : null,
        icon: const Icon(Icons.add),
      ),
    ]);
  }
}
