package org.lerot.mycontacts.lite;

import org.lerot.mycontacts.*;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;

/*
 * The contacts, read through the program's database connection and turned
 * into ContactCards. Reloads after contacts are saved anywhere in the
 * program (or another database is opened).
 */
public class ContactStore
{
	private static final DateTimeFormatter DAYMONTHYEAR = DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.UK);
	private static final DateTimeFormatter DAYMONTH = DateTimeFormatter.ofPattern("d MMMM", Locale.UK);

	private List<ContactCard> cards = List.of();
	private volatile boolean stale = true;
	private boolean typesLoaded;

	public ContactStore()
	{
		mcDataObject.addContactsListener(() -> stale = true);
	}

	// load the contacts if they have changed since last time; true if they did
	public boolean refresh()
	{
		if (!stale) return false;
		stale = false;
		load();
		return true;
	}

	public List<ContactCard> all()
	{
		return cards;
	}

	public List<ContactCard> search(String query)
	{
		if (query == null || query.isBlank()) return cards;
		return cards.stream().filter(c -> c.matches(query)).toList();
	}

	public Optional<ContactCard> find(int id)
	{
		return cards.stream().filter(c -> c.id() == id).findFirst();
	}

	private void load()
	{
		if (!typesLoaded)
		{
			mcDataTypes.loadTypes();
			mcAttributeTypes.loadAttributeTypes();
			typesLoaded = true;
		}
		Map<Integer, mcContact> contacts = new LinkedHashMap<>();
		for (Map<String, String> row : mcDataObject.doQuery(
				"select distinct cid from attributeValues where root = 'tid'"))
		{
			mcContact contact = mcContact.getContact(row.get("cid"));
			if (contact != null) contacts.put(contact.getCID(), contact);
		}
		Map<Integer, List<Integer>> groups = groups(contacts.values());
		List<ContactCard> loaded = new ArrayList<>();
		for (mcContact contact : contacts.values())
			loaded.add(card(contact, groups, contacts));
		loaded.sort(Comparator.comparing(ContactCard::listName, String.CASE_INSENSITIVE_ORDER));
		cards = List.copyOf(loaded);
	}

	/*
	 * The groups each contact belongs to, in the order found: from its own
	 * memberof links, then from groups listing it with hasmember. Links hold
	 * the other contact's id ("000107").
	 */
	static Map<Integer, List<Integer>> groups(Collection<mcContact> contacts)
	{
		Map<Integer, List<Integer>> groups = new HashMap<>();
		for (mcContact c : contacts)
			for (Map.Entry<String, mcAttribute> e : c.getAttributes().entrySet())
			{
				mcAttribute att = e.getValue();
				Integer other = linkedId(att.getValue());
				if (other == null) continue;
				if (att.getRoot().equalsIgnoreCase("memberof"))
					addGroup(groups, c.getCID(), other);
				else if (att.getRoot().equalsIgnoreCase("hasmember"))
					addGroup(groups, other, c.getCID());
			}
		return groups;
	}

	private static void addGroup(Map<Integer, List<Integer>> groups, int member, int group)
	{
		List<Integer> list = groups.computeIfAbsent(member, k -> new ArrayList<>());
		if (!list.contains(group)) list.add(group);
	}

	private static Integer linkedId(String value)
	{
		try
		{
			return value == null ? null : Integer.valueOf(value.trim());
		} catch (NumberFormatException e)
		{
			return null;
		}
	}

	// shown in the card's heading, whatever their Lite tick
	private static final Set<String> HEADING = Set.of("name", "photo");

	static ContactCard card(mcContact c, Map<Integer, List<Integer>> groups, Map<Integer, mcContact> contacts)
	{
		List<Integer> groupIds = groups.getOrDefault(c.getCID(), List.of());
		String addressFrom = null;
		List<ContactCard.Detail> details = new ArrayList<>();
		// the types ticked for Lite, in display order
		for (mcAttributeType type : mcAttributeTypes.getAll().values())
		{
			String key = type.getKey();
			String shown = type.getDisplaygroup();
			if (HEADING.contains(key) || shown == null || !shown.contains("L")) continue;
			String text = text(c.getAttribute(key, ""), type.getDataTypeKey());
			// no address of its own: that of the nearest group with one,
			// following groups of groups (Cloe, of Sam, of Tim & Claire)
			if (text == null && key.equals("address"))
			{
				Set<Integer> seen = new HashSet<>(Set.of(c.getCID()));
				Deque<Integer> next = new ArrayDeque<>(groupIds);
				while (text == null && !next.isEmpty())
				{
					mcContact group = contacts.get(next.poll());
					if (group == null || !seen.add(group.getCID())) continue;
					text = text(group.getAttribute("address", ""), type.getDataTypeKey());
					if (text != null) addressFrom = name(group);
					else next.addAll(groups.getOrDefault(group.getCID(), List.of()));
				}
			}
			if (text != null)
				details.add(new ContactCard.Detail(key, mcAttributeTypes.labelOf(key), type.getDataTypeKey(), text));
			// a date also shows with its qualifier as the label, such as a
			// couple's anniversary marked "Wedding"
			if ("date".equals(type.getDataTypeKey()))
				for (mcAttribute att : qualified(c, key))
				{
					String dated = text(att, "date");
					if (dated != null)
						details.add(new ContactCard.Detail(key, capitalised(att.getQualifier()), "date", dated));
				}
		}
		return new ContactCard(c.getCID(), listName(c), name(c), addressFrom, List.copyOf(details));
	}

	// the contact's details of this type that have a qualifier, by qualifier
	private static List<mcAttribute> qualified(mcContact c, String key)
	{
		List<mcAttribute> found = new ArrayList<>();
		for (Map.Entry<String, mcAttribute> e : c.getAttributes().entrySet())
		{
			mcAttribute att = e.getValue();
			if (att.getRoot().equalsIgnoreCase(key) && att.getQualifier() != null && !att.getQualifier().isBlank())
				found.add(att);
		}
		found.sort(Comparator.comparing(mcAttribute::getQualifier, String.CASE_INSENSITIVE_ORDER));
		return found;
	}

	private static String capitalised(String s)
	{
		s = s.trim();
		return s.substring(0, 1).toUpperCase(Locale.UK) + s.substring(1);
	}

	// a detail as the card shows it, by its kind of data; null if empty or
	// not shown as text (a photo or a link to another contact)
	private static String text(mcAttribute att, String datatype)
	{
		if (att == null || att.isEmpty()) return null;
		return switch (datatype == null ? "" : datatype)
		{
			case "address" -> address(att);
			case "date" -> date(att);
			case "image", "link" -> null;
			default -> tidy(att.getValue());
		};
	}

	// the contact's photo, or null if it has none or it cannot be read
	public BufferedImage photo(int id)
	{
		mcContact contact = mcContact.getContact(String.valueOf(id));
		mcAttribute att = contact == null ? null : contact.getAttribute("photo", "");
		String value = att == null ? null : att.getValue();
		if (value == null || value.isBlank()) return null;
		try
		{
			return ImageIO.read(new ByteArrayInputStream(Base64.getMimeDecoder().decode(value)));
		} catch (IOException | IllegalArgumentException e)
		{
			return null;
		}
	}

	/*
	 * Save number (as +44...) as the contact's WhatsApp number, replacing
	 * any it had. The viewer reloads once it is committed. True if saved.
	 */
	public boolean setWhatsApp(int id, String number)
	{
		mcContact contact = mcContact.getContact(String.valueOf(id));
		if (contact == null) return false;
		mcAttribute att = contact.getAttribute("whatsapp", "");
		if (att == null) att = contact.createAttribute("whatsapp", "");
		att.setValue(PhoneNumber.of(number).international(), "now");
		return mcDataObject.current().transaction(att::dbupsertAttribute);
	}

	// the stored tid ("Surname  Forename"); getTID() is not filled in by loading
	private static String listName(mcContact c)
	{
		String listName = plain(c, "tid");
		return listName != null ? listName : name(c);
	}

	private static String name(mcContact c)
	{
		String name = tidy(c.getName("Title Fn Mn Sn "));
		return name != null ? name : plain(c, "tid");
	}

	// the value of the plain attribute (no qualifier such as "old" or "alt1")
	private static String plain(mcContact c, String root)
	{
		mcAttribute att = c.getAttribute(root, "");
		return att == null ? null : tidy(att.getValue());
	}

	private static String address(mcAttribute att)
	{
		if (!(att.getDataType() instanceof mcAddressDataType type))
			return null;
		String block = type.getBlockFormattedValue(att.getValue(), "\n", false);
		if (block == null) return null;
		// drop blank lines and stray spaces
		StringJoiner lines = new StringJoiner("\n");
		for (String line : block.split("\n"))
			if (!line.isBlank()) lines.add(line.trim().replaceAll("\\s{2,}", " "));
		return lines.length() == 0 ? null : lines.toString();
	}

	// e.g. "2 March 1950", "2 March" (year unknown) or "1950" (only the year)
	private static String date(mcAttribute att)
	{
		String ymd = att.getFormattedValue("-"); // yyyy-mm-dd, 00 where unknown
		if (ymd == null) return null;
		String[] p = ymd.split("-");
		if (p.length != 3) return tidy(ymd);
		try
		{
			int year = Integer.parseInt(p[0].trim()), month = Integer.parseInt(p[1].trim()),
					day = Integer.parseInt(p[2].trim());
			if (month >= 1 && month <= 12 && day >= 1)
			{
				if (year > 0) return LocalDate.of(year, month, day).format(DAYMONTHYEAR);
				return LocalDate.of(2000, month, day).format(DAYMONTH);
			}
			return year > 0 ? String.valueOf(year) : null;
		} catch (RuntimeException e)
		{
			return tidy(ymd);
		}
	}

	// trimmed, single-spaced, or null if empty
	private static String tidy(String s)
	{
		if (s == null) return null;
		s = s.trim().replaceAll("[ \\t]{2,}", " ");
		return s.isEmpty() || s.equalsIgnoreCase("null") ? null : s;
	}
}
