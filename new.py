import tkinter as tk
from tkinter import messagebox

class Page(tk.Frame):
    def __init__(self,parent,name):
        super().__init__(parent)
        tk.Label(self, text=name, font = ('Segoe UI', 20, 'bold')).pack(pady = 12)

class App(tk.Tk):
    def __init__(self):
        super().__init__()
        self.title('Form')
        self.geometry('440x360')
        container = tk.Frame(self)
        container.pack(fill="both", expand='true')
        self.pages = {}

        for p in ('Home', 'Login', 'Summary'):
            page = Page(container, p)
            self.pages[p] = page
            page.grid(row = 0, column = 0, sticky='nsew')


        self.show('Home')
        tk.Label(self.pages["Home"], text="Welcome to Student GUI").pack(pady=20)
        tk.Label(self.pages["Home"], text="Enter your details on the next page").pack(
            pady=20
        )

        # Form
        tk.Label(
            self.pages["Login"],
            text="Please enter your details:",
            font=("Segoe UI", 12, "bold"),
        ).pack(pady=8)
        form_frame = tk.Frame(self.pages["Login"])
        form_frame.pack(pady=8)

        tk.Label(form_frame, text="Name:").grid(
            row=0, column=0, sticky="e", padx=5, pady=5
        )
        self.name_entry = tk.Entry(form_frame, width=30)
        self.name_entry.grid(row=0, column=1, pady=5)

        tk.Label(form_frame, text="Branch:").grid(
            row=1, column=0, sticky="e", padx=5, pady=5
        )
        self.branch_entry = tk.Entry(form_frame, width=30)
        self.branch_entry.grid(row=1, column=1, pady=5)

        tk.Label(form_frame, text="Rollno:").grid(
            row=2, column=0, sticky="e", padx=5, pady=5
        )
        self.rollno_entry = tk.Entry(form_frame, width=30)
        self.rollno_entry.grid(row=2, column=1, pady=5)

        self.summary_label = tk.Label(self.pages['Summary'], font = ('Segoe UI', 12, 'bold'))
        self.summary_label.pack(pady = 20)

        tk.Button(self.pages["Login"], text="Submit", command=self.on_submit).pack(pady=12)

        nav = tk.Frame(self, bd=1, relief="raised")
        nav.pack(fill="x", side="bottom")

        for p in ("Home", "Login", "Summary"):
            tk.Button(nav, text=p, command=lambda p=p: self.show(p)).pack(
                side="left", padx=6, pady=6
            )

    def show(self, page):
        self.pages[page].tkraise()

    def on_submit(self):
        name = self.name_entry.get().strip()
        branch = self.branch_entry.get().strip()
        rollno = self.rollno_entry.get().strip()

        messagebox.showinfo('Submitted', f"Thank you for entering the information {name}! Your details are recorded")
        info = f"Student information:\nName: {name}\nBranch: {branch}\nRollno: {rollno}\n\nForm Submitted!"
        self.summary_label.config(text=info)
        self.show("Summary")


if __name__ == "__main__":
    App().mainloop()
