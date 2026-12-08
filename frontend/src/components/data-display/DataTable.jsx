import { ChevronDown, ChevronUp, ChevronsUpDown } from "lucide-react";
import {
  Table,
  TableBody,
  TableCell,
  TableHead,
  TableHeader,
  TableRow,
} from "@/components/ui/table";
import { EmptyState } from "@/components/feedback/EmptyState";
import { cn } from "@/lib/utils";

export function DataTable({
  columns,
  rows,
  getRowId = (_, index) => index,
  emptyTitle = "No records",
  emptyDescription,
  onSort,
  sort,
  className,
  caption,
}) {
  if (!rows?.length)
    return (
      <EmptyState
        title={emptyTitle}
        description={emptyDescription}
        className={className}
      />
    );
  const SortIcon =
    sort?.direction === "asc"
      ? ChevronUp
      : sort?.direction === "desc"
        ? ChevronDown
        : ChevronsUpDown;
  return (
    <Table className={className}>
      <caption className="sr-only">{caption || "Data table"}</caption>
      <TableHeader>
        <TableRow>
          {columns.map((column) => (
            <TableHead
              key={column.id || column.accessor}
              className={column.className}
            >
              {column.sortable ? (
                <button
                  type="button"
                  className="inline-flex items-center gap-1 font-bold"
                  onClick={() => onSort?.(column)}
                >
                  {column.header}
                  <SortIcon className="size-3.5" />
                </button>
              ) : (
                column.header
              )}
            </TableHead>
          ))}
        </TableRow>
      </TableHeader>
      <TableBody>
        {rows.map((row, index) => (
          <TableRow key={getRowId(row, index)}>
            {columns.map((column) => (
              <TableCell
                key={column.id || column.accessor}
                className={cn(column.cellClassName)}
              >
                {column.cell ? column.cell(row, index) : row[column.accessor]}
              </TableCell>
            ))}
          </TableRow>
        ))}
      </TableBody>
    </Table>
  );
}
