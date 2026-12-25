import { render, screen, waitFor } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it, vi } from "vitest";
import { DeleteMessageDialog } from "./delete-message-dialog";

describe("DeleteMessageDialog", () => {
  it("asks for confirmation before deleting", async () => {
    const onConfirm = vi.fn().mockResolvedValue(undefined);
    render(<DeleteMessageDialog onConfirm={onConfirm} />);

    await userEvent.click(screen.getByRole("button", { name: "Delete" }));
    expect(screen.getByRole("alertdialog")).toHaveTextContent("Delete this message?");
    expect(onConfirm).not.toHaveBeenCalled();

    await userEvent.click(screen.getByRole("button", { name: "Delete" }));
    expect(onConfirm).toHaveBeenCalledOnce();
    await waitFor(() => expect(screen.queryByRole("alertdialog")).not.toBeInTheDocument());
  });

  it("does nothing when cancelled", async () => {
    const onConfirm = vi.fn();
    render(<DeleteMessageDialog onConfirm={onConfirm} />);

    await userEvent.click(screen.getByRole("button", { name: "Delete" }));
    await userEvent.click(screen.getByRole("button", { name: "Cancel" }));

    expect(onConfirm).not.toHaveBeenCalled();
  });

  it("keeps the dialog open and shows the error when deleting fails", async () => {
    const onConfirm = vi.fn().mockRejectedValue(new Error("Message not found"));
    render(<DeleteMessageDialog onConfirm={onConfirm} />);

    await userEvent.click(screen.getByRole("button", { name: "Delete" }));
    await userEvent.click(screen.getByRole("button", { name: "Delete" }));

    expect(await screen.findByRole("alert")).toHaveTextContent("Message not found");
    expect(screen.getByRole("alertdialog")).toBeInTheDocument();
  });
});
