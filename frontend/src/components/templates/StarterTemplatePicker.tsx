import { FileText, Plus } from 'lucide-react';
import { STARTER_TEMPLATES } from '../../constants/starterTemplates';

interface StarterTemplatePickerProps {
  onSelect: (data: { subject: string; body: string }) => void;
  onSelectBlank: () => void;
}

export function StarterTemplatePicker({
  onSelect,
  onSelectBlank,
}: StarterTemplatePickerProps) {
  return (
    <div className="space-y-4">
      <div>
        <h2 className="text-lg font-semibold text-gray-900 dark:text-gray-100">
          Choose a starting point
        </h2>
        <p className="text-sm text-gray-500 dark:text-gray-400">
          Select a starter template or start with a blank form.
        </p>
      </div>

      <div className="grid grid-cols-1 gap-4 md:grid-cols-2">
        {STARTER_TEMPLATES.map((template) => (
          <button
            key={template.id}
            type="button"
            className="flex flex-col items-start gap-2 rounded-lg border border-gray-200 dark:border-gray-600 bg-white dark:bg-gray-800 p-4 text-left transition-colors hover:border-indigo-500 hover:bg-indigo-50 dark:hover:border-indigo-400 dark:hover:bg-indigo-900/30 focus:outline-none focus:ring-2 focus:ring-indigo-500 focus:ring-offset-2 dark:focus:ring-offset-gray-900"
            onClick={() =>
              onSelect({ subject: template.subject, body: template.body })
            }
          >
            <div className="flex items-center gap-2">
              <FileText className="h-5 w-5 text-indigo-600 dark:text-indigo-400" />
              <span className="font-medium text-gray-900 dark:text-gray-100">
                {template.label}
              </span>
            </div>
            <span className="text-sm text-gray-500 dark:text-gray-400">
              {template.description}
            </span>
          </button>
        ))}

        <button
          type="button"
          className="flex flex-col items-start gap-2 rounded-lg border border-dashed border-gray-300 dark:border-gray-600 bg-white dark:bg-gray-800 p-4 text-left transition-colors hover:border-gray-400 hover:bg-gray-50 dark:hover:border-gray-500 dark:hover:bg-gray-700 focus:outline-none focus:ring-2 focus:ring-indigo-500 focus:ring-offset-2 dark:focus:ring-offset-gray-900"
          onClick={onSelectBlank}
        >
          <div className="flex items-center gap-2">
            <Plus className="h-5 w-5 text-gray-400 dark:text-gray-500" />
            <span className="font-medium text-gray-900 dark:text-gray-100">Start Blank</span>
          </div>
          <span className="text-sm text-gray-500 dark:text-gray-400">
            Begin with an empty template form.
          </span>
        </button>
      </div>
    </div>
  );
}
