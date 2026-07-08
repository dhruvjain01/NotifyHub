import { PlaygroundProvider } from './context/PlaygroundContext';
import { TabNavigation } from './components/TabNavigation';
import { SetupTab } from './components/SetupTab';
import { ExplorerTab } from './components/ExplorerTab';
import { LiveFeedTab } from './components/LiveFeedTab';

export default function PlaygroundPage() {
  return (
    <PlaygroundProvider>
      <div className="space-y-6">
        <h1 className="text-2xl font-bold text-gray-900 dark:text-gray-100">
          API Playground
        </h1>
        <TabNavigation
          setupContent={<SetupTab />}
          explorerContent={<ExplorerTab />}
          liveFeedContent={(isActive) => <LiveFeedTab isActive={isActive} />}
        />
      </div>
    </PlaygroundProvider>
  );
}
