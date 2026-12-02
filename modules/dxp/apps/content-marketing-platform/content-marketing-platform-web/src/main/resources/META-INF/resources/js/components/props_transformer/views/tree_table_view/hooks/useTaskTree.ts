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

function applyTaskUpdate(task: ITask, update: ITaskItemsActionsTask): ITask {

	// The object entry API returns the task without the nested fields of the
	// search API, so keep the parent, the project and the subtasks.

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

function toTreeTask(task: ITask): TreeTask {

	// Rows loaded outside the data set keep their permissions under
	// "embedded", so copy them where the renderers and actions read them.

	return {
		...task,
		actions: task.actions ?? task.embedded.actions,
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
	const ownTaskIdsKeyRef = useRef<string | null>(null);

	// The page the items end with. The data set reads lastPage only when the
	// items are empty, which this hook never writes.

	const pageRef = useRef({lastPage: 1, page: 1});

	const setDataSetItems = useCallback(
		(newItems: ITask[], totalCount = dataSetRef.current.total) => {
			ownTaskIdsKeyRef.current = getTaskIdsKey(newItems);

			updateDataSetItems!({
				...pageRef.current,
				items: newItems,
				totalCount,
			});
		},
		[updateDataSetItems]
	);

	const fetchSubtasks = useCallback(
		async (parentTaskId: number) => {
			const {data} = await getSubtasks({apiURL, parentTaskId, sorts});

			return data?.items;
		},
		[apiURL, sorts]
	);

	// Keep the data set state at hand for the writes that follow a request.

	useEffect(() => {
		dataSetRef.current = {items, total};
	}, [items, total]);

	// The data set replaces the items on a reload, a sort or a filter, and this
	// hook replaces them when it writes rows. Only the first case drops the
	// subtasks of the expanded tasks, so load them again.

	useEffect(() => {
		if (getTaskIdsKey(items) === ownTaskIdsKeyRef.current) {
			return;
		}

		ownTaskIdsKeyRef.current = null;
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

	// The next page goes after the rows so far, including the subtasks of the
	// last expanded task.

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
