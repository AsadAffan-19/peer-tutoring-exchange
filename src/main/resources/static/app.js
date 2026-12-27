const $ = selector => document.querySelector(selector);
const preview = location.protocol === "file:";
const form = $("form");
const editor = $("#editor");
const details = $("#details");
let tutors = [], offers = [];
let showTutors = false;
let tag = "";
let toastTimer;

// All server requests go through this function.
async function api(path, method = "GET", data) {
  const response = await fetch("/api/" + path, {
    method,
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify(data)
  });
  if (response.status === 409) throw Error("That email already belongs to a tutor.");
  if (response.status === 400) throw Error("Check the email, required fields and tags.");
  if (response.status === 404) throw Error("This record is missing. Refresh the directory.");
  if (!response.ok) throw Error("The server could not complete this request. Try again.");
  return response.json();
}

async function load() {
  try {
    tutors = preview ? sampleTutors : await api("profiles");
    offers = preview ? sampleOffers : await api("listings");
    $("#preview").hidden = !preview;
    $("#add").hidden = preview;
    $("#contact").hidden = preview;
    $("#add").disabled = false;
    render();
  } catch {
    $("#results").replaceChildren();
    $("#add").disabled = true;
    emptyState("Couldn’t load the directory", "Check that Spring Boot and the database are running.", "Retry", load);
  }
}

function element(type, text, className = "") {
  const node = document.createElement(type);
  node.textContent = text;
  node.className = className;
  return node;
}

function toast(message) {
  clearTimeout(toastTimer);
  $("#toast").textContent = message;
  $("#toast").hidden = false;
  toastTimer = setTimeout(() => $("#toast").hidden = true, 3500);
}

function switchView(tutorView) {
  showTutors = tutorView;
  tag = "";
  $("#query").value = "";
  $("#filters").scrollLeft = 0;
  render();
}

function render() {
  $("#offers").setAttribute("aria-pressed", !showTutors);
  $("#tutors").setAttribute("aria-pressed", showTutors);
  $("#add").textContent = showTutors ? "＋ Add tutor" : "＋ New offer";
  $("#title").textContent = showTutors ? "Campus tutors" : "Tutoring offers";
  $("#query").placeholder = showTutors ? "Search by tutor or subject" : "Search by topic, tag or tutor";
  const items = showTutors ? tutors : offers;
  const subjects = new Set(items.flatMap(item => item.tags));
  $("#filters").replaceChildren();
  if (subjects.size) {
    for (const subject of ["", ...subjects]) {
      const button = element("button", subject || "All");
      button.setAttribute("aria-pressed", tag === subject);
      button.onclick = () => {
        tag = subject;
        for (const other of $("#filters").children) other.setAttribute("aria-pressed", button === other);
        showResults();
      };
      $("#filters").append(button);
    }
  }
  showResults();
}

function owner(offer) {
  return tutors.find(tutor => tutor.id === offer.ownerId);
}

function showResults() {
  const items = showTutors ? tutors : offers;
  const query = $("#query").value.trim().toLowerCase();
  const matches = items.filter(item => {
    const tutor = showTutors ? item : owner(item);
    const text = [item.title, item.description, item.bio, tutor?.name, ...item.tags].join(" ");
    return (!tag || item.tags.includes(tag)) && text.toLowerCase().includes(query);
  });
  const order = $("#order").value;
  if (order === "az") matches.sort((a, b) => (a.title || a.name).localeCompare(b.title || b.name));
  else matches.sort((a, b) => order === "old" ? a.id - b.id : b.id - a.id);
  $("#count").textContent = matches.length;
  $("#results").replaceChildren();
  $("#empty").hidden = true;
  for (const item of matches) addCard(item);

  if (!items.length && !tutors.length) {
    emptyState("Start with a tutor", "Create a profile first. Each offer needs a tutor.", "Add tutor", () => edit(true));
    $("#examples").hidden = false;
  } else if (!items.length) {
    emptyState("No offers yet", "Pick a tutor and share what they can teach.", "New offer", () => edit(false));
  } else if (!matches.length) {
    emptyState("No matches", "Try another keyword or clear the filters.", "Clear filters", () => switchView(showTutors));
  }
}

function emptyState(title, hint, action, onClick) {
  $("#empty").hidden = false;
  $("#message").textContent = title;
  $("#hint").textContent = hint;
  $("#action").textContent = action;
  $("#action").onclick = onClick;
  $("#action").hidden = false;
  $("#examples").hidden = true;
}

const colors = [["#ffeadb", "#9d4615"], ["#dbf4ed", "#116653"], ["#eee6ff", "#683bb6"],
                ["#ffe4ee", "#a23261"], ["#fff1ce", "#85540b"], ["#e1ebff", "#2c55b0"]];
function color(node, index) {
  const [background, ink] = colors[index % colors.length];
  node.style.background = background;
  node.style.color = ink;
}

function initials(tutor) {
  return tutor.name.split(/\s+/).slice(0, 2).map(word => word[0]).join("").toUpperCase();
}

function addCard(item) {
  const tutor = showTutors ? item : owner(item);
  const card = $("#card").content.firstElementChild.cloneNode(true);
  const tile = card.querySelector(".tile");

  const icons = { sql:"database", figma:"design", maths:"dice", dsa:"nodes", java:"code", collections:"layers" };
  if (showTutors) tile.textContent = initials(tutor);
  else {
    const subject = item.tags.find(t => Object.hasOwn(icons, t));
    const icon = subject ? icons[subject] : "book";
    tile.innerHTML = '<svg aria-hidden="true"><use href="#' + icon + '"/></svg>';
  }
  color(tile, item.id);
  card.querySelector("h3").textContent = item.name || item.title;
  card.querySelector(".description").textContent = item.bio || item.description;
  for (const value of item.tags) card.querySelector(".tags").append(element("span", value));
  const byline = card.querySelector(".byline");
  if (showTutors) {
    const n = offers.filter(offer => offer.ownerId === item.id).length;
    byline.textContent = n === 1 ? "1 tutoring offer" : n + " tutoring offers";
  } else if (tutor) {
    const avatar = element("span", initials(tutor), "avatar");
    color(avatar, tutor.id);
    byline.append(avatar, tutor.name);
  }
  const open = card.querySelector(".open");
  open.setAttribute("aria-label", "View " + (item.name || item.title));
  open.onclick = () => view(item);
  $("#results").append(card);
}

function row(text, click) {
  const button = element("button", text, "row");
  button.onclick = click;
  $("#detailBody").append(button);
}

async function view(item) {
  const isTutor = !item.ownerId;
  const tutor = isTutor ? item : owner(item);
  if (!tutor) return toast("Tutor missing. Refresh the directory.");
  const title = element("h2", item.name || item.title);
  title.id = "detailTitle";
  const body = $("#detailBody");
  body.replaceChildren(title, element("p", item.bio || item.description));
  const tags = element("div", "", "tags");
  for (const value of item.tags) tags.append(element("span", value));
  body.append(tags);
  if (isTutor) {
    body.append(element("p", tutor.email), element("h3", "Tutoring offers"));
    try {
      const list = preview ? offers.filter(o => o.ownerId === item.id) : await api("listings/by-owner/" + item.id);
      if (!body.contains(title)) return;
      if (!list.length) body.append(element("p", "No offers yet."));
      for (const offer of list) row(offer.title, () => view(offer));
    } catch (error) { body.append(element("p", error.message)); }
  } else {
    body.append(element("h3", "Your tutor"));
    row(tutor.name, () => view(tutor));
  }
  $("#contact").href = "mailto:" + encodeURIComponent(tutor.email).replace("%40", "@");
  $("#edit").hidden = preview;
  $("#edit").onclick = () => { details.close(); edit(isTutor, item); };
  if (!details.open) details.showModal();
  details.scrollTop = 0;
}

function edit(isTutor, item = null, nextOffer = false) {
  form.reset();
  const type = isTutor ? "tutor" : "offer";
  $("#formTitle").textContent = item ? "Edit " + type : isTutor ? "Add tutor" : "New offer";
  $("#intro").textContent = nextOffer ? "First create a tutor profile. Then add their offer." : "";
  $("#profileFields").disabled = $("#profileFields").hidden = !isTutor;
  $("#offerFields").disabled = $("#offerFields").hidden = isTutor;
  const select = form.elements.ownerId;
  select.replaceChildren(new Option("Choose a tutor", ""));
  for (const tutor of tutors) select.add(new Option(tutor.name + " · " + tutor.email, tutor.id));
  if (item) {
    for (const key of Object.keys(item)) {
      if (key !== "id") form.elements[key].value = key === "tags" ? item.tags.join(", ") : item[key];
    }
  }
  $(".error").textContent = "";
  $("#save").textContent = nextOffer ? "Save and continue" : item ? "Save changes" : "Add " + type;
  form.onsubmit = async event => {
    event.preventDefault();
    const data = Object.fromEntries(new FormData(form));
    for (const key of Object.keys(data)) data[key] = data[key].trim();
    if (Object.values(data).includes("")) return $(".error").textContent = "Fill in every field.";
    data.tags = data.tags.split(",").map(value => value.trim());
    if (data.tags.length > 10 || data.tags.some(t => !t || t.length > 40)) {
      return $(".error").textContent = "Use 1–10 non-empty tags, up to 40 characters each.";
    }
    if (!isTutor) data.ownerId = Number(data.ownerId);
    const path = isTutor ? "profiles" : "listings";
    $("#save").disabled = true;
    try {
      const saved = item ? await api(path + "/" + item.id, "PUT", data) : await api(path, "POST", data);
      editor.close();
      const list = isTutor ? tutors : offers;
      if (item) list[list.findIndex(entry => entry.id === saved.id)] = saved;
      else list.push(saved);
      switchView(isTutor);
      toast((saved.name || saved.title) + " saved");
      if (nextOffer) {
        edit(false);
        select.value = saved.id;
      }
    } catch (error) { $(".error").textContent = error.message; }
    finally { $("#save").disabled = false; }
  };
  editor.showModal();
}

$("#examples").onclick = async () => {
  $("#examples").disabled = true;
  const ids = {};
  try {
    for (const { id, ...data } of sampleTutors) ids[id] = (await api("profiles", "POST", data)).id;
    for (const { id, ownerId, ...data } of sampleOffers) {
      await api("listings", "POST", { ...data, ownerId: ids[ownerId] });
    }
    toast("Added 5 tutors and 6 offers");
  } catch (error) { toast(error.message); }
  finally { await load(); $("#examples").disabled = false; }
};

$("#tutors").onclick = () => switchView(true);
$("#offers").onclick = () => switchView(false);
$("#query").oninput = showResults;
$("#order").onchange = showResults;
$("#add").onclick = () => edit(showTutors || !tutors.length, null, !showTutors && !tutors.length);
$("#cancel").onclick = () => editor.close();
for (const button of document.querySelectorAll(".close")) button.onclick = () => button.closest("dialog").close();
document.onkeydown = event => {
  if (event.key === "/" && !document.querySelector("dialog[open]") && document.activeElement !== $("#query")) {
    event.preventDefault();
    $("#query").focus();
  }
};
load();
