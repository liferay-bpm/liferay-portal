/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {
	IDataSetData,
	IDataSetPageData,
	TSort,
} from '@liferay/frontend-data-set-web';
import {Key, useCallback, useEffect, useMemo, useRef, useState} from 'react';

import {getSubtasks} from '../../../../../utils/api';
import {ITask, ITaskItemsActionsTask} from '../../../../../utils/types';

export type TreeTask = ITask & {children?: TreeTask[]; id: number};

/**
 * Merges `update`, the task a row action returns (like after Assign to Me or
 * Update Due Date), into `task`, the same task in the data set items. The row
 * action gets `update` from the object entry API, which leaves out the nested
 * fields of the search API, so the merged task keeps the parent, the project,
 * and the subtasks of `task`.
 */
function applyTaskUpdate(task: ITask, update: ITaskItemsActionsTask): ITask {
	return {
		...task,
		actions: update.actions ?? task.actions,
		embedded: {
			...(update.embedded as unknown as ITask['embedded']),
			cmpTaskToCMPTasks: task.embedded.cmpTaskToCMPTasks,
			r_cmpProjectToCMPTasks_c_cmpProject:
				task.embedded.r_cmpProjectToCMPTasks_c_cmpProject,
			r_cmpTaskToCMPTasks_c_cmpTask:
				task.embedded.r_cmpTaskToCMPTasks_c_cmpTask,
		},
	};
}

function getParentTaskId(task: ITask) {
	return task.embedded.r_cmpTaskToCMPTasks_c_cmpTaskId;
}

function getTaskIdsKey(tasks: ITask[]) {
	return tasks.map((task) => task.embedded.id).join();
}

/**
 * Puts the subtasks right after their task, in place of the ones loaded
 * before.
 */
function insertSubtasks(items: ITask[], taskId: number, subtasks: ITask[]) {
	const otherItems = removeSubtasks(items, [taskId]);

	const index = otherItems.findIndex((task) => task.embedded.id === taskId);

	if (index === -1) {
		return otherItems;
	}

	return [
		...otherItems.slice(0, index + 1),
		...subtasks,
		...otherItems.slice(index + 1),
	];
}

/**
 * Removes the subtasks of the given tasks, and the subtasks of those, which
 * follow their task in the items.
 */
function removeSubtasks(items: ITask[], taskIds: number[]) {
	const removedParentTaskIds = new Set(taskIds);

	return items.filter((task) => {
		const parentTaskId = getParentTaskId(task);

		if (parentTaskId && removedParentTaskIds.has(parentTaskId)) {
			removedParentTaskIds.add(task.embedded.id);

			return false;
		}

		return true;
	});
}

/**
 * Converts `task` into a table row by adding `id`, the key Clay uses for
 * each row.
 */
function toTreeTask(task: ITask): TreeTask {
	return {
		...task,
		id: task.embedded.id,
	};
}

/**
 * Keeps every row the view shows in the data set items, so the data set
 * selects them like any other row: the top-level tasks, which grow with the
 * pages this hook requests, and the subtasks of the expanded tasks, which
 * follow their task. The tree nests the subtasks under their task. A search
 * or a filter lists the tasks flat, as the data set loads them.
 */
export default function useTaskTree({
	apiURL,
	flat,
	items,
	requestPage,
	sorts,
	total,
	updateDataSetItems,
}: {
	apiURL: string;
	flat: boolean;
	items: ITask[];
	requestPage?: (page: number) => Promise<IDataSetPageData>;
	sorts?: TSort[];
	total: number;
	updateDataSetItems?: (dataSetData: IDataSetData) => void;
}) {
	const [expandedKeys, setExpandedKeys] = useState(new Set<Key>());

	const dataSetRef = useRef({items, total});

	// This holds a key for the items setDataSetItems last set, like "1,2,5".
	// The effect that reloads the subtasks of the expanded tasks compares it
	// with the current items, so it skips those updates and runs only when the
	// data set replaces the items itself, for example after a sort or a filter.

	const lastSetTaskIdsKeyRef = useRef<string | null>(null);

	// This tracks the page number of the previous page loaded, so loadMore
	// requests the one after it. It also stores lastPage, the final page
	// number, which updateDataSetItems switches to when a page comes back
	// empty, for example after deleting every task on the final page.

	const pageRef = useRef({lastPage: 1, page: 1});

	const fetchSubtasks = useCallback(
		async (parentTaskId: number) => {
			const {data} = await getSubtasks({apiURL, parentTaskId, sorts});

			return data?.items;
		},
		[apiURL, sorts]
	);

	const setDataSetItems = useCallback(
		(newItems: ITask[], totalCount = dataSetRef.current.total) => {
			lastSetTaskIdsKeyRef.current = getTaskIdsKey(newItems);

			updateDataSetItems!({
				...pageRef.current,
				items: newItems,
				totalCount,
			});
		},
		[updateDataSetItems]
	);

	/**
	 * Loads the next page of top-level tasks and adds it to the end of the
	 * data set items. Tasks already in the items are skipped. Returns the
	 * tasks it added.
	 */
	const loadMore = useCallback(async () => {
		const requestedItems = items;

		const data = await requestPage!(pageRef.current.page + 1);

		if (data.stale || dataSetRef.current.items !== requestedItems) {
			return [];
		}

		const taskIds = new Set(requestedItems.map((task) => task.embedded.id));

		const nextTasks = (data.items as ITask[]).filter(
			(task) => !taskIds.has(task.embedded.id)
		);

		pageRef.current = {lastPage: data.lastPage, page: data.page};

		setDataSetItems([...requestedItems, ...nextTasks], data.totalCount);

		return nextTasks;
	}, [items, requestPage, setDataSetItems]);

	const loadSubtasks = useCallback(
		async (task: ITask) => {
			const {data, error} = await getSubtasks({
				apiURL,
				parentTaskId: task.embedded.id,
				sorts,
			});

			if (!data) {
				throw new Error(error);
			}

			setDataSetItems(
				insertSubtasks(
					dataSetRef.current.items,
					task.embedded.id,
					data.items
				)
			);

			return data.items;
		},
		[apiURL, setDataSetItems, sorts]
	);

	// Clay reports the expanded rows after a collapse too, so the subtasks of
	// the collapsed tasks leave the items and the data set stops counting them
	// as rows.

	const onExpandedChange = useCallback(
		(newExpandedKeys: Set<Key>) => {
			const collapsedTaskIds = dataSetRef.current.items
				.map((task) => task.embedded.id)
				.filter(
					(taskId) =>
						expandedKeys.has(taskId) && !newExpandedKeys.has(taskId)
				);

			if (collapsedTaskIds.length) {
				setDataSetItems(
					removeSubtasks(dataSetRef.current.items, collapsedTaskIds)
				);
			}

			setExpandedKeys(newExpandedKeys);
		},
		[expandedKeys, setDataSetItems]
	);

	const updateTask = useCallback(
		(update: ITaskItemsActionsTask) =>
			setDataSetItems(
				dataSetRef.current.items.map((task) =>
					task.embedded.id === update.embedded.id
						? applyTaskUpdate(task, update)
						: task
				)
			),
		[setDataSetItems]
	);

	const treeTasks = useMemo(() => {
		if (flat) {
			return items.map(toTreeTask);
		}

		const subtasksByTaskId = new Map<number, ITask[]>();

		items.forEach((task) => {
			const parentTaskId = getParentTaskId(task);

			if (parentTaskId) {
				subtasksByTaskId.set(parentTaskId, [
					...(subtasksByTaskId.get(parentTaskId) ?? []),
					task,
				]);
			}
		});

		const buildTreeTasks = (tasks: ITask[]): TreeTask[] =>
			tasks.map((task) => {
				const subtasks = subtasksByTaskId.get(task.embedded.id);
				const treeTask = toTreeTask(task);

				return subtasks
					? {...treeTask, children: buildTreeTasks(subtasks)}
					: treeTask;
			});

		return buildTreeTasks(items.filter((task) => !getParentTaskId(task)));
	}, [flat, items]);

	const hasMore =
		!!requestPage && !!updateDataSetItems && treeTasks.length < total;

	// Copy the latest items and total into dataSetRef. Without it, a callback
	// waiting on a request would use the items from when it started and drop
	// rows added since, like the subtasks of another expanded task.

	useEffect(() => {
		dataSetRef.current = {items, total};
	}, [items, total]);

	// Reload the subtasks of the expanded tasks when the data set replaces the
	// items, like after a reload, a sort, or a filter. Without it, the expanded
	// tasks would show no subtasks, since the new items only have the first
	// page of top-level tasks. Items set by setDataSetItems are skipped.

	useEffect(() => {
		if (getTaskIdsKey(items) === lastSetTaskIdsKeyRef.current) {
			return;
		}

		lastSetTaskIdsKeyRef.current = null;
		pageRef.current = {lastPage: 1, page: 1};

		const taskIds = flat
			? []
			: items
					.filter((task) => expandedKeys.has(task.embedded.id))
					.map((task) => task.embedded.id);

		if (!taskIds.length) {
			return;
		}

		let ignore = false;

		Promise.all(taskIds.map(fetchSubtasks)).then((subtasksList) => {
			if (ignore) {
				return;
			}

			setDataSetItems(
				subtasksList.reduce<ITask[]>(
					(newItems, subtasks, index) =>
						subtasks
							? insertSubtasks(newItems, taskIds[index], subtasks)
							: newItems,
					items
				)
			);
		});

		return () => {
			ignore = true;
		};
	}, [expandedKeys, fetchSubtasks, flat, items, setDataSetItems]);

	return {
		expandedKeys,
		hasMore,
		loadMore,
		loadSubtasks,
		onExpandedChange,
		treeTasks,
		updateTask,
	};
}
