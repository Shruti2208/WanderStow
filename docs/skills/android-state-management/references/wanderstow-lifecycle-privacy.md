# WanderStow lifecycle and privacy

- Let the scheduler and persisted pack metadata own download progress. A recreated screen observes that state. Test cancel, retry, and interruption between download and validation.
- Start recording from a user action in the visible app. The location foreground service owns the running session; durable checkpoints allow the UI to recover route points and show an interrupted recording after process loss.
- Handle permission changes and unavailable GPS explicitly. Keep raw coordinates out of analytics and crash metadata.
- Store lightweight theme and units preferences in DataStore. Keep user data and recordings in durable storage when they must survive recreation or app relaunch.
