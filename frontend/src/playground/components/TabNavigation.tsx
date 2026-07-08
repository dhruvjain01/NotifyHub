import { useState } from 'react';

type TabKey = 'setup' | 'explorer' | 'liveFeed';

interface Tab {
  key: TabKey;
  label: string;
}

const tabs: Tab[] = [
  { key: 'setup', label: 'Setup' },
  { key: 'explorer', label: 'API Explorer' },
  { key: 'liveFeed', label: 'Live Feed' },
];

interface TabNavProps {
  setupContent: React.ReactNode;
  explorerContent: React.ReactNode;
  liveFeedContent: (isActive: boolean) => React.ReactNode;
}

export function TabNavigation({ setupContent, explorerContent, liveFeedContent }: TabNavProps) {
  const [activeTab, setActiveTab] = useState<TabKey>('setup');

  return (
    <div>
      {/* Tab Navigation */}
      <div className="border-b border-gray-200 dark:border-gray-700">
        <nav className="-mb-px flex space-x-8" aria-label="Tabs">
          {tabs.map((tab) => (
            <button
              key={tab.key}
              onClick={() => setActiveTab(tab.key)}
              className={`whitespace-nowrap border-b-2 px-1 py-3 text-sm font-medium transition-colors ${
                activeTab === tab.key
                  ? 'border-blue-500 text-blue-600 dark:border-blue-400 dark:text-blue-400'
                  : 'border-transparent text-gray-500 hover:border-gray-300 hover:text-gray-700 dark:text-gray-400 dark:hover:border-gray-600 dark:hover:text-gray-300'
              }`}
            >
              {tab.label}
            </button>
          ))}
        </nav>
      </div>

      {/* Tab Content */}
      <div className="mt-6">
        {activeTab === 'setup' && setupContent}
        {activeTab === 'explorer' && explorerContent}
        {activeTab === 'liveFeed' && liveFeedContent(activeTab === 'liveFeed')}
      </div>
    </div>
  );
}
